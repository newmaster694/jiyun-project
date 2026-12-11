package com.jiyun.common.security;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;

/**
 * 双会话体系的统一读取入口。
 * <p>
 * 关键点是一切读取都必须先确认「当前线程有 Sa-Token 上下文」。定时任务、MQTT 消费线程、
 * 设备回调等非请求线程没有上下文，直接调 StpUtil 会抛异常；这些线程属于系统身份，
 * 不应受数据权限约束。
 */
public final class JiyunSessions {
	
	/** 客户会话的 loginType，与各服务的 StpCustomerUtil 保持一致 */
	public static final String CUSTOMER_LOGIN_TYPE = "customer";
	
	private static final StpLogic CUSTOMER_STP = new StpLogic(CUSTOMER_LOGIN_TYPE);
	
	private JiyunSessions() {
	}
	
	/**
	 * 当前线程是否处于可读取 token 的请求上下文中。
	 */
	public static boolean contextAvailable() {
		try {
			return SaManager.getSaTokenContext().isValid();
		} catch (Exception e) {
			return false;
		}
	}
	
	public static Long currentEmployeeId() {
		if (!contextAvailable()) {
			return null;
		}
		try {
			Object loginId = StpUtil.getLoginIdDefaultNull();
			return loginId == null ? null : Long.parseLong(loginId.toString());
		} catch (Exception e) {
			return null;
		}
	}
	
	public static Long currentCustomerId() {
		if (!contextAvailable()) {
			return null;
		}
		try {
			Object loginId = CUSTOMER_STP.getLoginIdDefaultNull();
			return loginId == null ? null : Long.parseLong(loginId.toString());
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * 读取当前员工的权限快照；未登录、无上下文或尚未写入快照时返回 null。
	 */
	public static EmployeeScope currentEmployeeScope() {
		Long employeeId = currentEmployeeId();
		if (employeeId == null) {
			return null;
		}
		SaSession session = StpUtil.getSessionByLoginId(employeeId, false);
		return session == null ? null : EmployeeScope.read(session);
	}
	
	/**
	 * 登录成功后写入权限快照。此时会话可能尚未创建（首次登录），用 true 允许创建。
	 */
	public static void saveEmployeeScope(Long employeeId, EmployeeScope scope) {
		SaSession session = StpUtil.getSessionByLoginId(employeeId, true);
		scope.write(session);
	}
	
	/**
	 * 角色或仓库绑定变更时清空快照，让数据权限插件在下一次访问时强制要求重新登录，
	 * 避免带着旧范围继续查数据。
	 */
	public static void clearEmployeeScope(Long employeeId) {
		SaSession session = StpUtil.getSessionByLoginId(employeeId, false);
		if (session != null) {
			session.delete(EmployeeScope.KEY_DATA_SCOPE);
			session.delete(EmployeeScope.KEY_ROLE_CODES);
			session.delete(EmployeeScope.KEY_WAREHOUSE_ID);
		}
	}
}
