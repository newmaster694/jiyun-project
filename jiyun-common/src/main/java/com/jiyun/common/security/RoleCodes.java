package com.jiyun.common.security;

/**
 * 内置角色码。
 * <p>
 * 之所以要固化在代码里：{@code @SaCheckRole} 的注解值必须是编译期常量，
 * 角色码一旦和数据库里的 role_code 对不上，接口就会直接 403。
 * 新增岗位时先在这里补常量，再在「系统管理-角色」里建同名 role_code 的角色。
 */
public final class RoleCodes {
	
	/** 系统管理员：全部数据范围 */
	public static final String ADMIN = "admin";
	
	/** 仓管员：本仓库的库存、分拣、包裹、工单 */
	public static final String WAREHOUSE_MANAGER = "warehouse_manager";
	
	/** 设备运维：本仓库的物联网设备、环境数据、告警 */
	public static final String DEVICE_OPS = "device_ops";
	
	/** 客服：跨仓库处理客诉工单与订单审核 */
	public static final String CUSTOMER_SERVICE = "customer_service";
	
	private RoleCodes() {
	}
}
