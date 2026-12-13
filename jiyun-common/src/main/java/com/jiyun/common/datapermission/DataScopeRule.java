package com.jiyun.common.datapermission;

import java.util.Arrays;
import java.util.List;

/**
 * 单张表的数据隔离规则：声明这张表按哪些列做仓库隔离、客户隔离、本人隔离。
 * <p>
 * 刻意做成显式注册而不是"有 warehouse_id 列就自动隔离"：设备回调、定时任务、库存原子扣减
 * 这些写入路径同样会经过 MyBatis 拦截器，一旦误加过滤条件，轻则查不到数据，重则把
 * 「update 影响 0 行」当成成功导致业务静默出错。哪些表参与隔离必须由业务方逐表声明。
 */
public final class DataScopeRule {
	
	private String warehouseColumn;
	
	private String customerColumn;
	
	private List<String> selfColumns = List.of();
	
	public static DataScopeRule rule() {
		return new DataScopeRule();
	}
	
	/**
	 * 员工 WAREHOUSE 范围下按该列过滤。列名可传主键（如 wms_warehouse 用 id），
	 * 表示"这张表的一行就是一个仓库"。
	 */
	public DataScopeRule warehouse(String column) {
		this.warehouseColumn = column;
		return this;
	}
	
	/**
	 * 纯客户账号（只挂「客户」角色）下按该列过滤，通常是 customer_id，
	 * 列值就是 sys_user.id。
	 */
	public DataScopeRule customer(String column) {
		this.customerColumn = column;
		return this;
	}
	
	/**
	 * 员工 SELF 范围下按这些列做 OR 匹配（如工单表的 assignee_id / creator_id）。
	 */
	public DataScopeRule self(String... columns) {
		this.selfColumns = Arrays.asList(columns);
		return this;
	}
	
	public String warehouseColumn() {
		return warehouseColumn;
	}
	
	public String customerColumn() {
		return customerColumn;
	}
	
	public List<String> selfColumns() {
		return selfColumns;
	}
}
