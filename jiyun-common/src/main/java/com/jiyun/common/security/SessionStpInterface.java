package com.jiyun.common.security;

import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpInterface;

import java.util.List;

/**
 * 基于会话快照的角色提供者，让 {@code @SaCheckRole(type = StpKit.SYS_USER_TYPE)} 在未接入
 * jiyun-system 库的服务里也能生效。
 * <p>
 * Sa-Token 全局只允许一个 StpInterface 实现。jiyun-admin 自己注册了查库版本，
 * 这里用 ConditionalOnMissingBean 退让，保证 admin 仍以数据库为权威来源；
 * warehouse/iot/order/logistics 没有查库能力，走会话快照。
 */
public class SessionStpInterface implements StpInterface {
	
	@Override
	public List<String> getPermissionList(Object loginId, String loginType) {
		// 本项目刻意不做 permission，权限粒度停在角色层
		return List.of();
	}
	
	@Override
	public List<String> getRoleList(Object loginId, String loginType) {
		// 只认 sys_user 体系，原生 StpUtil（loginType=login）一律不给角色
		if (!StpKit.SYS_USER_TYPE.equals(loginType)) {
			return List.of();
		}
		SaSession session = StpKit.SYS_USER.getSessionByLoginId(loginId, false);
		UserScope scope = session == null ? null : UserScope.read(session);
		return scope == null || scope.roleCodes() == null ? List.of() : scope.roleCodes();
	}
}
