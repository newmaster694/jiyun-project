package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.jiyun.admin.dao.SysOperLogMapper;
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
	private final SysOperLogMapper sysOperLogMapper;
	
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
}
