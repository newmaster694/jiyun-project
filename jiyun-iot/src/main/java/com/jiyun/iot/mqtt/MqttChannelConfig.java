package com.jiyun.iot.mqtt;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.messaging.MessageChannel;

/**
 * MQTT 消息通道定义（无条件注册）。
 * <p>
 * MqttGateway 上的 @MessagingGateway 由 Spring Integration 无条件扫描，
 * 且启动时即按名称解析 defaultRequestChannel，因此通道 Bean 必须始终存在，
 * 不能放进 @ConditionalOnProperty 的 MqttConfig 中；
 * 通道只是进程内队列，真正连接 EMQX 的适配器/处理器才受 iot.mqtt.enabled 开关控制。
 */
@Configuration
public class MqttChannelConfig {
	
	@Bean
	public MessageChannel mqttInboundChannel() {
		return new DirectChannel();
	}
	
	@Bean
	public MessageChannel mqttOutboundChannel() {
		return new DirectChannel();
	}
}
