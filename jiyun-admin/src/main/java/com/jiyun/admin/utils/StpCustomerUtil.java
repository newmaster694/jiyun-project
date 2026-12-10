package com.jiyun.admin.utils;

import cn.dev33.satoken.stp.StpLogic;

/**
 * 客户端多账号体系的 Sa-Token 操作入口
 * <p>
 * 系统员工使用默认的 {@link cn.dev33.satoken.stp.StpUtil}（loginType=login），
 * 客户使用本类（loginType=customer），两套会话互相隔离。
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
