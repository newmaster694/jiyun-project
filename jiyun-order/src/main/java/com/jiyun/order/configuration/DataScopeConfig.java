package com.jiyun.order.configuration;

import com.jiyun.common.datapermission.DataScopeRule;
import com.jiyun.common.datapermission.DataScopeRuleMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * jiyun-order 的数据权限规则。
 * <p>
 * order.warehouse_id 与 oms_parcel.warehouse_id 是隔离列；
 * customer_id 列同时让纯客户账号（只挂 customer 角色）的查询自动收敛到本人订单，
 * 与 OrderServiceImpl 里手写的归属校验形成双保险。
 */
@Configuration
public class DataScopeConfig {
	
	@Bean
	public DataScopeRuleMap orderDataScopeRules() {
		return DataScopeRuleMap.builder()
				.put("order", DataScopeRule.rule()
						.warehouse("warehouse_id")
						.customer("customer_id")
						.self("audit_user_id"))
				.put("oms_parcel", DataScopeRule.rule().warehouse("warehouse_id"))
				.build();
	}
}
