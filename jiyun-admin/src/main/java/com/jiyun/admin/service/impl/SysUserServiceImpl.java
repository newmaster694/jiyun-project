package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.entity.SysPermission;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.domain.entity.SysUserRole;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.service.ISysPermissionService;
import com.jiyun.admin.service.ISysRoleService;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Service
public class SysUserServiceImpl implements ISysUserService {
	
	private final SysUserMapper sysUserMapper;
	private final SysUserRoleMapper sysUserRoleMapper;
	
	private final ISysRoleService sysRoleService;
	private final ISysPermissionService sysPermissionService;
	
	@Transactional
	@Override
	public void addSysUser(SysUserDTO sysUserDTO) {
		SysUser user = BeanUtil.copyProperties(sysUserDTO, SysUser.class);
		
		String passwordHash = BCrypt.hashpw(sysUserDTO.password(), BCrypt.gensalt(10));
		user.setPasswordHash(passwordHash);
		
		user.setCreateAt(LocalDateTime.now()).setUpdateAt(LocalDateTime.now()).setIsDelete(false);
		
		sysUserMapper.insert(user);
		
		if (sysUserDTO.roles() != null) {
			List<SysUserRole> sysUserRoleList = sysUserDTO.roles().stream()
					.map(item -> new SysUserRole(user.getId(), item.getId())).toList();
			sysUserRoleMapper.insert(sysUserRoleList);
		}
	}
	
	@Transactional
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
					.set(SysUser::getEmail, null)
					.set(SysUser::getUpdateAt, LocalDateTime.now());
			
			sysUserMapper.update(updateWrapper);
		}
		
		sysUserMapper.deleteByIds(ids);
		
		LambdaQueryWrapper<SysUserRole> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(SysUserRole::getUserId, ids);
		
		sysUserRoleMapper.delete(queryWrapper);
	}
	
	@Transactional
	@Override
	public void updateUser(SysUserDTO sysUserDTO) {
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
			
			List<Long> roleIds = roleList.stream().map(SysRole::getId).toList();
			List<SysPermission> perList = sysPermissionService.getPerListByRoleIds(roleIds);
			result.setPermissionList(perList);
		}
		
		return result;
	}
}
