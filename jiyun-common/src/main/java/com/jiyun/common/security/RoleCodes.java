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
	
	/**
	 * 客户：下单方，同样是 sys_user 表里的账号，只是不绑仓库、不带员工岗位。
	 * <p>
	 * 客户端接口用这个角色收口；数据权限插件看到「只持有本角色」的账号时，
	 * 会把查询自动裁到本人的 customer_id 上（见 JiyunDataPermissionHandler）。
	 */
	public static final String CUSTOMER = "customer";
	
	private RoleCodes() {
	}
}
