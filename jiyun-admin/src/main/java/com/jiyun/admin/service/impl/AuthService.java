package com.jiyun.admin.service.impl;

import cn.dev33.satoken.stp.StpInterface;
import cn.dev33.satoken.stp.StpLogic;
import com.jiyun.admin.utils.StpCustomerUtil;
import com.jiyun.admin.dao.CustomerMapper;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.IEmployeeScopeService;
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
	
	private final IEmployeeScopeService employeeScopeService;
	
	public void createAuthHandler(String loginType, AuthDTO authDTO) {
		IAuthTemplate template;
		try {
			template = context.getBean(loginType, IAuthTemplate.class);
		} catch (Exception e) {
			throw new ServiceException("不支持的登录类型：" + loginType);
		}
		
		Long userId = template.authentication(authDTO);
		StpLogic stpLogic = template.stpLogic();
		stpLogic.login(userId);
		
		// 员工会话才写权限快照：角色 + 数据范围 + 所属仓库。
		// 必须在 login 之后，会话是 login 时才创建的。
		// 其它服务读不到 jiyun-system 库，全靠这份快照在共享 Redis 里带过去。
		if (!StpCustomerUtil.LOGIN_TYPE.equals(stpLogic.getLoginType())) {
			employeeScopeService.resolve(userId).write(stpLogic.getSessionByLoginId(userId));
		}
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
