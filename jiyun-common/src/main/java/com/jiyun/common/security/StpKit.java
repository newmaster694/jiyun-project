package com.jiyun.common.security;

import cn.dev33.satoken.stp.StpLogic;

/**
 * 多账号体系门面类，集中声明项目里所有的 Sa-Token 会话体系。
 * <p>
 * 每套体系是一个独立的 {@link StpLogic} 实例，token、Session、Redis key 前缀都按 loginType 隔离，
 * 因此员工登录不会污染客户会话，反之亦然。注解鉴权（{@code @SaCheckRole} 等）默认只校验原生
 * StpUtil（loginType=login），必须显式写 {@code type = StpKit.SYS_USER_TYPE} 才会落到本类的体系上。
 */
public final class StpKit {

	/** 员工端 loginType，对应 sys_user 表 */
	public static final String SYS_USER_TYPE = "sys_user";

	/** 客户端 loginType，对应 customer 表 */
	public static final String CUSTOMER_TYPE = "customer";

	/**
	 * 员工会话体系：管理 sys_user 表所有账号的登录与权限认证。
	 * <p>
	 * 这里刻意不复用原生 StpUtil，避免它的 loginType=login 与本体系混淆。
	 */
	public static final StpLogic SYS_USER = new StpLogic(SYS_USER_TYPE);

	/**
	 * 客户会话体系：管理 customer 表所有账号的登录。
	 * <p>
	 * 客户在 admin 登录后，同一 token 值可跨服务访问 order 等服务的客户接口（共享 Redis）。
	 */
	public static final StpLogic CUSTOMER = new StpLogic(CUSTOMER_TYPE);

	private StpKit() {
	}
}
