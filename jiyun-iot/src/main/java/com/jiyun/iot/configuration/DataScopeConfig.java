package com.jiyun.iot.configuration;

import com.jiyun.common.datapermission.DataScopeRule;
import com.jiyun.common.datapermission.DataScopeRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * jiyun-iot 的数据权限规则：环境传感器数据按仓库隔离。
 * <p>
 * alarm_rule 是全局阈值配置、iot_device_ota / iot_env_control_log 只有 device_id
 * 没有仓库列，都不注册——注册了也只会让设备回调链路写进无归属的行。
 */
@Configuration
public class DataScopeConfig {
	
	@Bean
	public DataScopeRules iotDataScopeRules() {
		return DataScopeRules.builder()
				.put("iot_device", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("iot_env_data", DataScopeRule.rule().warehouse("warehouse_id"))
				.put("alarm_record", DataScopeRule.rule()
						.warehouse("warehouse_id")
						.self("handled_user_id"))
				.put("alarm_notify", DataScopeRule.rule().self("receiver_id"))
				.build();
	}
}
