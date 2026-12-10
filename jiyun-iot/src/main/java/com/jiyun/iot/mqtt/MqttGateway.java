package com.jiyun.iot.mqtt;

import org.springframework.integration.annotation.MessagingGateway;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.handler.annotation.Header;

/**
 * MQTT 发布网关（iot.mqtt.enabled=true 时由 Spring Integration 代理到出站通道）
 */
@MessagingGateway(defaultRequestChannel = MqttConfig.OUTBOUND_CHANNEL)
public interface MqttGateway {
	
	void send(@Header(MqttHeaders.TOPIC) String topic, String payload);
}
