package com.jiyun.common.security;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.stp.StpLogic;

/**
 * 会话体系门面类，集中声明项目里所有的 Sa-Token 会话体系。
 * <p>
 * 员工与客户共用这一套体系：两者都是 {@code sys_user} 表里的行，靠 {@code sys_role} 里的角色区分身份，
 * token、Session、Redis key 前缀因此完全统一，不存在「同一个人在两端各有一个登录态」的问题。
 * <p>
 * 注解鉴权（{@code @SaCheckRole} 等）默认只校验原生 StpUtil（loginType=login），必须显式写
 * {@code type = StpKit.SYS_USER_TYPE} 才会落到本类的体系上。
 */
public final class StpKit {

	/**
	 * 会话体系的 loginType，同时是 {@code @SaCheckRole(type = ...)} 要填的常量。
	 */
	public static final String SYS_USER_TYPE = "sys_user";

	/**
	 * 系统用户会话体系：管理 sys_user 表所有账号（员工 + 客户）的登录与权限认证。
	 * <p>
	 * 这里刻意不复用原生 StpUtil，避免它的 loginType=login 与本体系混淆。
	 */
	public static final StpLogic SYS_USER = new StpLogic(SYS_USER_TYPE);

	/**
	 * 多个 JVM 的话要写这个方法注册一下，否则鉴权入口不加载这个类进入的 SaManager 仍然是默认的 StpLogic
	 */
	public static void register() {
		SaManager.putStpLogic(SYS_USER);
	}

	private StpKit() {
	}
}
