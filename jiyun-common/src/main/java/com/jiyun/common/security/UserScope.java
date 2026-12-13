package com.jiyun.common.security;

import cn.dev33.satoken.session.SaSession;

import java.util.List;

/**
 * 登录时写入 Sa-Token 会话的权限快照（员工与客户共用，两者都是 sys_user 的行）。
 * <p>
 * 之所以做成会话快照而不是每次查库：五个微服务各有独立数据库，
 * 用户-角色-仓库的关系只存在于 jiyun-system 库，warehouse/iot 这些服务
 * 既不该跨库直连，也不该每页查询都 Feign 回 admin。各服务共用同一份 Redis 和
 * token-name，登录时把结论写进会话，其它服务本地读即可，零远程调用。
 * <p>
 * 代价是快照会过期：改了角色或换绑仓库后必须刷新会话（见 admin 的会话刷新逻辑），
 * 否则要等用户重新登录才生效。
 * <p>
 * 会话里只存 String 与 List&lt;String&gt; 这类扁平值，避免 Redis 序列化器对自定义
 * 类型的兼容问题。
 */
public record UserScope(List<String> roleCodes, DataScope dataScope, Long warehouseId) {
	
	public static final String KEY_ROLE_CODES = "jiyunRoleCodes";
	
	public static final String KEY_DATA_SCOPE = "jiyunDataScope";
	
	public static final String KEY_WAREHOUSE_ID = "jiyunWarehouseId";
	
	/**
	 * 判断会话里是否已写入过快照，用于区分「没快照」和「快照里仓库为空」。
	 */
	public static boolean isPresent(SaSession session) {
		return session != null && session.get(KEY_DATA_SCOPE) != null;
	}
	
	public void write(SaSession session) {
		session.set(KEY_ROLE_CODES, roleCodes == null ? List.of() : List.copyOf(roleCodes));
		session.set(KEY_DATA_SCOPE, dataScope.name());
		// 不往 dataMap 里塞 null 值：Redis 序列化对 map 内的 null 处理不稳定，删键更可靠
		if (warehouseId == null) {
			session.delete(KEY_WAREHOUSE_ID);
		} else {
			session.set(KEY_WAREHOUSE_ID, String.valueOf(warehouseId));
		}
	}
	
	public static UserScope read(SaSession session) {
		Object scope = session.get(KEY_DATA_SCOPE);
		if (scope == null) {
			return null;
		}
		return new UserScope(readRoleCodes(session), DataScope.parse(String.valueOf(scope)),
				readWarehouseId(session));
	}
	
	private static List<String> readRoleCodes(SaSession session) {
		Object raw = session.get(KEY_ROLE_CODES);
		if (raw instanceof List<?> list) {
			return list.stream().map(String::valueOf).toList();
		}
		return List.of();
	}
	
	/**
	 * 数字经 JSON 序列化回读可能是 Integer/Long/String，统一按字符串再解析。
	 */
	private static Long readWarehouseId(SaSession session) {
		Object raw = session.get(KEY_WAREHOUSE_ID);
		if (raw == null || raw.toString().isBlank() || "null".equals(raw.toString())) {
			return null;
		}
		return Long.parseLong(raw.toString().trim());
	}
	
	public boolean hasRole(String roleCode) {
		return roleCodes != null && roleCodes.contains(roleCode);
	}
	
	/**
	 * 是否「纯客户」：只挂了客户角色，没有任何员工岗位。
	 * <p>
	 * 数据权限插件用这个判定决定要不要把查询裁到本人的 customer_id 上。
	 * 刻意不做「有客户角色就裁」，否则客服同时是自己名下订单的客户时，
	 * 处理工单会连别人的订单都查不出来。
	 */
	public boolean isCustomerOnly() {
		return roleCodes != null && roleCodes.size() == 1 && roleCodes.contains(RoleCodes.CUSTOMER);
	}
}
