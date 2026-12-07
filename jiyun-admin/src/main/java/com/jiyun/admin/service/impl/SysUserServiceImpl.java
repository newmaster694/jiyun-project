package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.domain.entity.SysUserRole;
import com.jiyun.admin.service.ISysUserService;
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
					.set(SysUser::getUsername, "账号已注销-" + item.getId())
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
}
