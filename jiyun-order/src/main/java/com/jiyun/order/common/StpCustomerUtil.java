package com.jiyun.order.common;

import cn.dev33.satoken.stp.StpLogic;

/**
 * 客户端多账号体系的 Sa-Token 操作入口（与 jiyun-admin 的 StpCustomerUtil 同一 loginType，
 * 共享 Redis 会话：客户在 admin 登录后，同一 token 可访问本服务的客户接口）
 */
public class StpCustomerUtil {
	
	public static final String LOGIN_TYPE = "customer";
	
	public static final StpLogic STP_LOGIC = new StpLogic(LOGIN_TYPE);
	
	private StpCustomerUtil() {
	}
	
	public static void login(Object id) {
		STP_LOGIC.login(id);
	}
	
	public static void logout() {
		STP_LOGIC.logout();
	}
	
	public static void checkLogin() {
		STP_LOGIC.checkLogin();
	}
	
	public static boolean isLogin() {
		return STP_LOGIC.isLogin();
	}
	
	public static long getLoginIdAsLong() {
		return STP_LOGIC.getLoginIdAsLong();
	}
}
