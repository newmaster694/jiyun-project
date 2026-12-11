package com.jiyun.warehouse.configuration;

import com.jiyun.common.datapermission.DataScopeRule;
import com.jiyun.common.datapermission.DataScopeRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * jiyun-warehouse 的数据权限规则：仓管员只看得到自己仓库的货物情况。
 * <p>
 * wms_warehouse 用主键 id 作为隔离列——这张表的一行就是一个仓库，
 * 所以 WAREHOUSE 范围的员工在仓库列表里只会看到自己那一条。
 * <p>
 * 未注册的表（wms_performance_rule 全局阈值配置、sys 类主数据）不参与隔离。
 */
@Configuration
public class DataScopeConfig {
	
	@Bean
	public DataScopeRules warehouseDataScopeRules() {
		return DataScopeRules.builder()
				.put("wms_warehouse", DataScopeRule.rule().warehouse("id"))
				.put("wms_location", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("wms_inventory", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("wms_stock_record", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("wms_inbound_record", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("wms_sort_channel", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("wms_sort_task", DataScopeRule.rule()
						.warehouse("warehouse_id")
						.self("intervene_user_id"))
				.put("wms_performance", DataScopeRule.rule()
						.warehouse("warehouse_id")
						.self("user_id"))
				.build();
	}
}
