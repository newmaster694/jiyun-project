package com.jiyun.admin.service.impl;

import cn.dev33.satoken.stp.StpInterface;
import com.jiyun.admin.utils.StpCustomerUtil;
import com.jiyun.admin.dao.CustomerMapper;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.authentication.IAuthTemplate;
import com.jiyun.common.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class AuthService implements StpInterface {
	
	private final SysRoleMapper sysRoleMapper;
	
	private final CustomerMapper customerMapper;
	
	private final ApplicationContext context;
	
	public void createAuthHandler(String loginType, AuthDTO authDTO) {
		IAuthTemplate template;
		try {
			template = context.getBean(loginType, IAuthTemplate.class);
		} catch (Exception e) {
			throw new ServiceException("不支持的登录类型：" + loginType);
		}
		
		Long userId = template.authentication(authDTO);
		template.stpLogic().login(userId);
	}
	
	@Override
	public List<String> getPermissionList(Object loginId, String loginType) {
		return List.of();
	}
	
	@Override
	public List<String> getRoleList(Object loginId, String loginType) {
		Long id = Long.parseLong(loginId.toString());
		
		if (StpCustomerUtil.LOGIN_TYPE.equals(loginType)) {
			Customer customer = customerMapper.selectById(id);
			return customer == null ? List.of() : List.of(customer.getRole());
		}
		
		List<SysRole> roleList = sysRoleMapper.selectListByUserId(id);
		return roleList.stream().map(SysRole::getRoleCode).toList();
	}
}
