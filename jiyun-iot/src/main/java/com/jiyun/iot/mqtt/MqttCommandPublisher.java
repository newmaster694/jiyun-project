package com.jiyun.iot.mqtt;

import com.jiyun.iot.configuration.MqttProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * MQTT 指令发布器：统一封装发布入口，MQTT 未启用时降级为日志并返回 false
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class MqttCommandPublisher {
	
	private final MqttProperties mqttProperties;
	private final ObjectProvider<MqttGateway> mqttGatewayProvider;
	
	/**
	 * @return 是否真实发布成功（MQTT 通道未启用返回 false）
	 */
	public boolean publish(String topic, String payload) {
		if (!mqttProperties.enabled()) {
			log.warn("MQTT 通道未启用，指令未下发：topic={}，payload={}", topic, payload);
			return false;
		}
		
		MqttGateway gateway = mqttGatewayProvider.getIfAvailable();
		if (gateway == null) {
			log.warn("MQTT 网关不可用，指令未下发：topic={}", topic);
			return false;
		}
		
		gateway.send(topic, payload);
		log.info("MQTT 指令已发布：topic={}", topic);
		return true;
	}
}
