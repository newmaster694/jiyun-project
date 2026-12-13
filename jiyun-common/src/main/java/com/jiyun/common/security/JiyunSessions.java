package com.jiyun.common.security;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.session.SaSession;

/**
 * 会话的统一读取入口，会话体系本身见 {@link StpKit}。
 * <p>
 * 关键点是一切读取都必须先确认「当前线程有 Sa-Token 上下文」。定时任务、MQTT 消费线程、
 * 设备回调等非请求线程没有上下文，直接调 StpKit 会抛异常；这些线程属于系统身份，
 * 不应受数据权限约束。
 */
public final class JiyunSessions {
	
	private JiyunSessions() {
	}
	
	/**
	 * 当前线程没有可读取 token 的 Sa-Token 上下文（非 HTTP 请求线程，或上下文尚未初始化）。
	 * <p>
	 * 注意方法名带 Missing：SaManager 的 {@code isValid()} 为 true 才代表「有上下文」，
	 * 这里取反后返回，调用方一律写成「缺上下文就走系统身份分支」，读反会直接导致数据权限失效。
	 */
	public static boolean contextMissing() {
		try {
			return !SaManager.getSaTokenContext().isValid();
		} catch (Exception e) {
			// 上下文对象本身拿不到（非 Web 线程、异步线程池），同样按「无上下文」处理
			return true;
		}
	}
	
	/**
	 * 当前登录用户 id（员工和客户都是 sys_user.id）；
	 * 无上下文、未登录、非 sys_user 体系或 id 非数字时返回 null。
	 * 返回 null 是数据权限「不过滤」的开关，所以这里宁可吞异常也不能抛出。
	 */
	public static Long currentUserId() {
		if (contextMissing()) {
			return null;
		}
		try {
			Object loginId = StpKit.SYS_USER.getLoginIdDefaultNull();
			return loginId == null ? null : Long.parseLong(loginId.toString());
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * 读取当前用户的权限快照；未登录、无上下文或尚未写入快照时返回 null。
	 */
	public static UserScope currentUserScope() {
		Long userId = currentUserId();
		if (userId == null) {
			return null;
		}
		SaSession session = StpKit.SYS_USER.getSessionByLoginId(userId, false);
		return session == null ? null : UserScope.read(session);
	}
}
