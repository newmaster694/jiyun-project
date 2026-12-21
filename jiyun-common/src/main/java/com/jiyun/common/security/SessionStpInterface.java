package com.jiyun.common.security;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpInterface;

import java.util.List;

/**
 * 基于会话快照的角色提供者，让 {@code @SaCheckRole(type = StpKit.SYS_USER_TYPE)} 在各个独立的微服务里面也能生效
 * <p>
 * Sa-Token 全局只允许一个 StpInterface 实现。warehouse/iot/order/logistics 没有查库能力，走会话快照。
 */
public class SessionStpInterface implements StpInterface {
	
	@Override
	public List<String> getPermissionList(Object loginId, String loginType) {
		return List.of();
	}
	
	@Override
	public List<String> getRoleList(Object loginId, String loginType) {
		// 只认 sys_user 体系，原生 StpUtil（loginType=login）一律不给角色
		if (!StpKit.SYS_USER_TYPE.equals(loginType)) {
			return List.of();
		}
		SaSession session = StpKit.SYS_USER.getSessionByLoginId(loginId, false);
		
		//这里还是拿 Redis 里面的角色码集合
		UserScope scope = session == null ? null : UserScope.read(session);
		return scope == null || scope.roleCodes() == null ? List.of() : scope.roleCodes();
	}
}
