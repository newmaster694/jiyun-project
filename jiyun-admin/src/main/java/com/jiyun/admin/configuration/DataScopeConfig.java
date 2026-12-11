package com.jiyun.admin.configuration;

import com.jiyun.common.datapermission.DataScopeRule;
import com.jiyun.common.datapermission.DataScopeRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * jiyun-admin 的数据权限规则。
 * <p>
 * 只注册工单与操作日志：客户、员工、角色、工单规则属于「管理主数据」，
 * 靠 @SaCheckRole 控制谁能调接口，而不是按行隔离，否则仓管员连自己的角色都看不到。
 */
@Configuration
public class DataScopeConfig {
	
	@Bean
	public DataScopeRules adminDataScopeRules() {
		return DataScopeRules.builder()
				// warehouse_id 为空的历史/总部级工单，对 WAREHOUSE 范围员工天然不可见
				.put("work_order", DataScopeRule.rule()
						.warehouse("warehouse_id")
						.customer("customer_id")
						.self("assignee_id", "creator_id"))
				.put("sys_oper_log", DataScopeRule.rule().self("user_id"))
				.build();
	}
}
