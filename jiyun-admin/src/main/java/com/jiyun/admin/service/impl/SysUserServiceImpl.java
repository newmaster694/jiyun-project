package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.dto.WarehouseBindingDTO;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.domain.entity.SysUserRole;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.domain.vo.UserOptionVO;
import com.jiyun.admin.service.IUserScopeService;
import com.jiyun.admin.service.ISysRoleService;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class SysUserServiceImpl implements ISysUserService {
	
	/**
	 * 选择器一次返回的最大条数。超过就得靠 keyword 收窄，而不是把整张名册下发到浏览器。
	 */
	private static final int OPTION_LIMIT = 50;
	
	private final SysUserMapper sysUserMapper;
	private final SysUserRoleMapper sysUserRoleMapper;
	
	private final ISysRoleService sysRoleService;
	private final IUserScopeService userScopeService;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void addSysUser(SysUserDTO sysUserDTO) {
		checkUserUnique(sysUserDTO, null);
		
		SysUser user = BeanUtil.copyProperties(sysUserDTO, SysUser.class);
		
		String passwordHash = BCrypt.hashpw(sysUserDTO.password(), BCrypt.gensalt(10));
		user.setPasswordHash(passwordHash);
		
		user.setIsDelete(false);
		
		sysUserMapper.insert(user);
		
		if (sysUserDTO.roles() != null) {
			List<SysUserRole> sysUserRoleList = sysUserDTO.roles().stream()
					.map(item -> new SysUserRole(user.getId(), item.getId())).toList();
			sysUserRoleMapper.insert(sysUserRoleList);
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeUser(List<Long> ids) {
		//将这些 id 对应的系统用户查询出来
		List<SysUser> sysUserList = sysUserMapper.selectByIds(ids);
		if (sysUserList.isEmpty()) {
			return;
		}
		
		//将查出的系统用户列表做处理（包括用户名加上删除时间，清空手机号、邮箱号等唯一信息，将 isDelete 字段设置为1）
		for (SysUser item : sysUserList) {
			LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
			
			// 这里要单独设置 updateWrapper，因为直接给字段设置为 null 值的话 mp 会默认跳过
			updateWrapper.eq(SysUser::getId, item.getId())
					.set(SysUser::getUsername, "账号已注销")
					.set(SysUser::getPhone, null)
					.set(SysUser::getEmail, null);
			
			sysUserMapper.update(updateWrapper);
		}
		
		sysUserMapper.deleteByIds(ids);
		
		LambdaQueryWrapper<SysUserRole> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUserRole::getUserId, ids);
		
		sysUserRoleMapper.delete(queryWrapper);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateUser(SysUserDTO sysUserDTO) {
		checkUserUnique(sysUserDTO, sysUserDTO.id());
		
		SysUser user = BeanUtil.copyProperties(sysUserDTO, SysUser.class);
		sysUserMapper.updateById(user);
		
		if (sysUserDTO.roles() != null) {
			//把原来的角色都删除
			LambdaQueryWrapper<SysUserRole> queryWrapper = new LambdaQueryWrapper<>();
			
			//delete * from sys_user_role where user_id in #{userId}
			queryWrapper.in(SysUserRole::getUserId, sysUserDTO.id());
			
			sysUserRoleMapper.delete(queryWrapper);
			
			//添加新的角色
			List<SysUserRole> sysUserRoleList = sysUserDTO.roles().stream()
					.map(item -> new SysUserRole(user.getId(), item.getId())).toList();
			sysUserRoleMapper.insert(sysUserRoleList);
		}
		
		// 改完角色或换绑仓库必须同步会话快照，否则数据权限插件还按旧范围过滤
		userScopeService.refreshSession(sysUserDTO.id());
	}
	
	@Override
	public PageResult<SysUserVO> getUserPage(Integer number, Integer limit, QuerySysUserDTO condition) {
		String username = condition.username();
		
		List<Long> uidList;
		
		//构造查询条件
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(username), SysUser::getUsername, username);
		
		Long roleId = condition.roleId();
		if (roleId != null) {
			uidList = sysUserRoleMapper.selectUserList(roleId);
			if (uidList.isEmpty()) {
				//这个分支代表查询条件中的角色下没有任何用户，直接返回空
				return new PageResult<>(List.of(), 0L);
			}
			queryWrapper.in(SysUser::getId, uidList);
		}
		
		Page<SysUser> page = sysUserMapper.selectPage(new Page<>(number, limit), queryWrapper);
		
		List<SysUserVO> records = page.getRecords().stream()
				.map(item -> BeanUtil.copyProperties(item, SysUserVO.class))
				.toList();
		
		return new PageResult<>(records, page.getTotal());
	}
	
	@Override
	public SysUserDetailsVO getUserDetails(Long id) {
		SysUser sysUser = sysUserMapper.selectById(id);
		
		//这里要判空
		if (sysUser == null) {
			throw new ServiceException("用户不存在或者已被删除");
		}
		
		SysUserDetailsVO result = BeanUtil.copyProperties(sysUser, SysUserDetailsVO.class);
		
		List<SysRole> roleList = sysRoleService.getUserRoleById(id);
		
		if (roleList != null && !roleList.isEmpty()) {
			result.setRoleList(roleList);
		}
		
		return result;
	}
	
	@Override
	public List<UserOptionVO> listUsersByRoleCode(String roleCode, String keyword) {
		SysRole role = findRoleByCode(roleCode);
		if (role == null) {
			return List.of();
		}
		
		List<Long> userIds = sysUserRoleMapper.selectUserList(role.getId());
		if (userIds.isEmpty()) {
			return List.of();
		}
		
		// 只 select 选择器要用的列：这个接口不是管理员级，别把密码散列读进内存再靠 VO 挡
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUser::getId, userIds)
				.select(SysUser::getId, SysUser::getUsername, SysUser::getRealName, SysUser::getWarehouseId)
				.and(StrUtil.isNotBlank(keyword),
						w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword))
				.orderByAsc(SysUser::getRealName);
		
		// 客户这类角色人数可能很多，选择器靠 keyword 远程搜，这里兜底截断，不把整张名册发给浏览器
		return sysUserMapper.selectPage(new Page<>(1, OPTION_LIMIT), queryWrapper).getRecords().stream()
				.map(item -> BeanUtil.copyProperties(item, UserOptionVO.class))
				.toList();
	}
	
	@Override
	public List<UserOptionVO> listUsersByIds(List<Long> ids) {
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUser::getId, ids)
				.select(SysUser::getId, SysUser::getUsername, SysUser::getRealName, SysUser::getWarehouseId);
		
		return sysUserMapper.selectList(queryWrapper).stream()
				.map(item -> BeanUtil.copyProperties(item, UserOptionVO.class))
				.toList();
	}
	
	@Override
	public List<Long> filterUserIdsByRole(List<Long> userIds, String roleCode) {
		SysRole role = findRoleByCode(roleCode);
		if (role == null) {
			return List.of();
		}
		
		Set<Long> members = new HashSet<>(sysUserRoleMapper.selectUserList(role.getId()));
		if (members.isEmpty()) {
			return List.of();
		}
		
		// 走一次 sys_user 而不是只信关联表：逻辑删除的账号在 sys_user_role 里可能还留着行
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUser::getId, userIds)
				.select(SysUser::getId);
		
		return sysUserMapper.selectList(queryWrapper).stream()
				.map(SysUser::getId)
				.filter(members::contains)
				.toList();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void bindWarehouseUsers(WarehouseBindingDTO warehouseBindingDTO) {
		SysRole role = findRoleByCode(warehouseBindingDTO.roleCode());
		if (role == null) {
			throw new ServiceException("角色不存在：" + warehouseBindingDTO.roleCode());
		}
		
		List<Long> roleUserIds = sysUserRoleMapper.selectUserList(role.getId());
		if (roleUserIds.isEmpty()) {
			return;
		}
		
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUser::getId, roleUserIds)
				.select(SysUser::getId, SysUser::getWarehouseId);
		List<SysUser> members = sysUserMapper.selectList(queryWrapper);
		
		Set<Long> wanted = new HashSet<>(warehouseBindingDTO.userIdsOrEmpty());
		List<Long> toBind = new ArrayList<>();
		List<Long> toUnbind = new ArrayList<>();
		
		for (SysUser member : members) {
			boolean alreadyHere = Objects.equals(member.getWarehouseId(), warehouseBindingDTO.warehouseId());
			if (wanted.contains(member.getId())) {
				// 不在本仓库的都要写一次，包括从别的仓库改绑过来的
				if (!alreadyHere) {
					toBind.add(member.getId());
				}
			} else if (alreadyHere) {
				toUnbind.add(member.getId());
			}
		}
		
		if (!toBind.isEmpty()) {
			LambdaUpdateWrapper<SysUser> bindWrapper = new LambdaUpdateWrapper<>();
			bindWrapper.in(SysUser::getId, toBind)
					.set(SysUser::getWarehouseId, warehouseBindingDTO.warehouseId());
			sysUserMapper.update(bindWrapper);
		}
		
		if (!toUnbind.isEmpty()) {
			LambdaUpdateWrapper<SysUser> unbindWrapper = new LambdaUpdateWrapper<>();
			unbindWrapper.in(SysUser::getId, toUnbind)
					.set(SysUser::getWarehouseId, null);
			sysUserMapper.update(unbindWrapper);
		}
		
		toBind.addAll(toUnbind);
		userScopeService.refreshSessions(toBind);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public int unbindWarehouses(List<Long> warehouseIds) {
		if (warehouseIds == null || warehouseIds.isEmpty()) {
			return 0;
		}
		
		// 先把人捞出来再清：清空之后就按原仓库查不到这批人，会话快照也就没得刷了
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUser::getWarehouseId, warehouseIds)
				.select(SysUser::getId);
		List<Long> userIds = sysUserMapper.selectList(queryWrapper).stream()
				.map(SysUser::getId)
				.toList();
		
		if (userIds.isEmpty()) {
			return 0;
		}
		
		LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.in(SysUser::getId, userIds)
				.set(SysUser::getWarehouseId, null);
		sysUserMapper.update(updateWrapper);
		
		userScopeService.refreshSessions(userIds);
		return userIds.size();
	}
	
	private SysRole findRoleByCode(String roleCode) {
		LambdaQueryWrapper<SysRole> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(SysRole::getRoleCode, roleCode);
		return sysRoleService.getOne(queryWrapper, false);
	}
	
	/**
	 * 校验用户名、身份证、手机号、邮箱是否已被占用，更新场景排除自身。
	 * 客户账号没有身份证，仓库账号也常常不填手机邮箱，所以空值直接跳过。
	 */
	private void checkUserUnique(SysUserDTO sysUserDTO, Long excludeId) {
		checkUnique(SysUser::getUsername, sysUserDTO.username(), "用户名已被注册", excludeId);
		checkUnique(SysUser::getIdCard, sysUserDTO.idCard(), "身份证号已被注册", excludeId);
		checkUnique(SysUser::getPhone, sysUserDTO.phone(), "手机号已被注册", excludeId);
		checkUnique(SysUser::getEmail, sysUserDTO.email(), "邮箱号已被注册", excludeId);
	}
	
	private void checkUnique(SFunction<SysUser, ?> column, String value, String message, Long excludeId) {
		if (StrUtil.isBlank(value)) {
			return;
		}
		
		LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(column, value)
				.ne(excludeId != null, SysUser::getId, excludeId);
		
		if (sysUserMapper.exists(queryWrapper)) {
			throw new ServiceException(message);
		}
	}
}
