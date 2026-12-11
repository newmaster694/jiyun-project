package com.jiyun.common.security;

import java.util.Arrays;

/**
 * 员工数据范围（RBAC 在数据层的边界，落在 sys_role.data_scope 上）。
 * 接口层由 role_code 决定「能不能调这个接口」，数据范围决定「能看到哪些行」。
 */
public enum DataScope {
	
	/** 全部数据可见 */
	ALL(3),
	
	/** 仅所属仓库的数据可见 */
	WAREHOUSE(2),
	
	/** 仅与本人相关的记录可见 */
	SELF(1);
	
	private final int rank;
	
	DataScope(int rank) {
		this.rank = rank;
	}
	
	/**
	 * 一个员工可能挂多个角色，取范围最大的那个，避免出现「普通员工 + 管理员」被降级。
	 */
	public static DataScope widest(DataScope left, DataScope right) {
		if (left == null) {
			return right;
		}
		if (right == null) {
			return left;
		}
		return left.rank >= right.rank ? left : right;
	}
	
	/**
	 * 容忍脏数据：库里 data_scope 被写成未知值时按最保守的 SELF 处理。
	 */
	public static DataScope parse(String code) {
		return Arrays.stream(values())
				.filter(scope -> scope.name().equalsIgnoreCase(code))
				.findFirst()
				.orElse(SELF);
	}
}
