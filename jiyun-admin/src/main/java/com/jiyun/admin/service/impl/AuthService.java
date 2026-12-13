package com.jiyun.admin.service.impl;

import cn.dev33.satoken.stp.StpInterface;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.IUserScopeService;
import com.jiyun.admin.service.authentication.IAuthTemplate;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.security.StpKit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class AuthService implements StpInterface {
	
	private final SysRoleMapper sysRoleMapper;
	
	private final ApplicationContext context;
	
	private final IUserScopeService userScopeService;
	
	public void createAuthHandler(String loginType, AuthDTO authDTO) {
		IAuthTemplate template;
		try {
			template = context.getBean(loginType, IAuthTemplate.class);
		} catch (Exception e) {
			throw new ServiceException("不支持的登录类型：" + loginType);
		}
		
		Long userId = template.authentication(authDTO);
		StpKit.SYS_USER.login(userId);
		
		// 权限快照：角色 + 数据范围 + 所属仓库。必须在 login 之后，会话是 login 时才创建的。其它服务读不到 jiyun-system 库，全靠这份快照在共享 Redis 里带过去。
		userScopeService.resolve(userId).write(StpKit.SYS_USER.getSessionByLoginId(userId));
	}
	
	@Override
	public List<String> getPermissionList(Object loginId, String loginType) {
		return List.of();
	}
	
	@Override
	public List<String> getRoleList(Object loginId, String loginType) {
		if (!StpKit.SYS_USER_TYPE.equals(loginType)) {
			return List.of();
		}
		return sysRoleMapper.selectListByUserId(Long.parseLong(loginId.toString())).stream()
				.map(SysRole::getRoleCode)
				.toList();
	}
}
