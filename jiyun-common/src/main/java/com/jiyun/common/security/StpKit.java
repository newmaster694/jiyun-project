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
	 * 把 {@link #SYS_USER} 注册进 SaManager 的体系表，重复调用无副作用。
	 * <p>
	 * 必须显式调用一次，不能依赖「访问过 SYS_USER 字段就算注册好了」：注解里的
	 * {@code type = SYS_USER_TYPE} 是编译期字符串常量，会被内联进注解，读它不会触发本类的静态初始化，
	 * 而 Sa-Token 的注解鉴权走的是 {@code SaManager.getStpLogic(type, false)}——按字符串查表、
	 * 查不到直接抛「未能获取对应StpLogic」，不会替你补建。
	 * <p>
	 * 这里刻意不把 StpLogic 声明成 Spring Bean 借容器加载：SaBeanInject 会把容器里的 StpLogic
	 * 注入成 StpUtil 的全局体系，等于把原生 login 体系换成 sys_user。
	 */
	public static void register() {
		SaManager.putStpLogic(SYS_USER);
	}

	private StpKit() {
	}
}
