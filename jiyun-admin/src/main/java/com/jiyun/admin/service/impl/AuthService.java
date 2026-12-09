package com.jiyun.admin.service.impl;

import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpUtil;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.authentication.IAuthTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class AuthService implements StpInterface {
	
	private final SysRoleMapper sysRoleMapper;
	
	private final ApplicationContext context;
	
	public void createAuthHandler(String loginType, AuthDTO authDTO) {
		IAuthTemplate template = context.getBean(loginType, IAuthTemplate.class);
		Long userId = template.authentication(authDTO);
		StpUtil.login(userId);
	}
	
	@Override
	public List<String> getPermissionList(Object loginId, String loginType) {
		return List.of();
	}
	
	@Override
	public List<String> getRoleList(Object loginId, String loginType) {
		List<SysRole> roleList = sysRoleMapper.selectListByUserId(Long.parseLong(loginId.toString()));
		return roleList.stream().map(SysRole::getRoleCode).toList();
	}
}
