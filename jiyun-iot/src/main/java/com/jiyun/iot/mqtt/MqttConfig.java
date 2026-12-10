package com.jiyun.iot.mqtt;

import cn.hutool.core.util.StrUtil;
import com.jiyun.iot.configuration.MqttProperties;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.messaging.MessageChannel;

/**
 * EMQX 接入配置
 * 订阅 环境上报/入库上报/分拣回报 三类主题，发布通道供指令下发。
 * 默认关闭（iot.mqtt.enabled=false），EMQX 就绪后开启；
 * 通道 Bean 见 {@link MqttChannelConfig}（无条件注册，MqttGateway 启动时按名称解析）。
 */
@Configuration
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")
public class MqttConfig {
	
	public static final String INBOUND_CHANNEL = "mqttInboundChannel";
	public static final String OUTBOUND_CHANNEL = "mqttOutboundChannel";
	
	@Bean
	public MqttPahoClientFactory mqttClientFactory(MqttProperties properties) {
		MqttConnectOptions options = new MqttConnectOptions();
		options.setServerURIs(new String[]{properties.url()});
		options.setAutomaticReconnect(true);
		options.setCleanSession(true);
		if (StrUtil.isNotBlank(properties.username())) {
			options.setUserName(properties.username());
			options.setPassword(properties.password().toCharArray());
		}
		
		DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
		factory.setConnectionOptions(options);
		return factory;
	}
	
	/**
	 * 入站适配器：订阅设备上行主题（+ 为单层通配，匹配任意设备id）
	 */
	@Bean
	public MqttPahoMessageDrivenChannelAdapter mqttInboundAdapter(MqttPahoClientFactory factory,
	                                                              MqttProperties properties,
	                                                              @Qualifier(INBOUND_CHANNEL) MessageChannel mqttInboundChannel) {
		MqttPahoMessageDrivenChannelAdapter adapter = new MqttPahoMessageDrivenChannelAdapter(
				properties.clientId() + "-inbound", factory,
				MqttTopics.ENV_REPORT_PREFIX + "+",
				MqttTopics.INBOUND_REPORT_PREFIX + "+",
				MqttTopics.SORT_RESULT_PREFIX + "+");
		adapter.setQos(1);
		adapter.setConverter(new DefaultPahoMessageConverter());
		adapter.setOutputChannel(mqttInboundChannel);
		return adapter;
	}
	
	/**
	 * 出站处理器：指令下行发布
	 */
	@Bean
	@ServiceActivator(inputChannel = OUTBOUND_CHANNEL)
	public MqttPahoMessageHandler mqttOutboundHandler(MqttPahoClientFactory factory, MqttProperties properties) {
		MqttPahoMessageHandler handler = new MqttPahoMessageHandler(properties.clientId() + "-outbound", factory);
		handler.setAsync(true);
		handler.setDefaultQos(1);
		return handler;
	}
}
