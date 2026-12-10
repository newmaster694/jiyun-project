package com.jiyun.gateway.common;

import cn.dev33.satoken.stp.StpLogic;

/**
 * 客户端多账号体系的 Sa-Token 操作入口（与各服务同一 loginType=customer，共享 Redis 会话）
 */
public class StpCustomerUtil {
	
	public static final String LOGIN_TYPE = "customer";
	
	public static final StpLogic STP_LOGIC = new StpLogic(LOGIN_TYPE);
	
	private StpCustomerUtil() {
	}
	
	public static void checkLogin() {
		STP_LOGIC.checkLogin();
	}
	
	public static boolean isLogin() {
		return STP_LOGIC.isLogin();
	}
}
