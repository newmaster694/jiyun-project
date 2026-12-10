package com.jiyun.iot.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * MQTT(EMQX) 接入配置，iot.mqtt.enabled=true 时生效
 */
@ConfigurationProperties(prefix = "iot.mqtt")
public record MqttProperties(boolean enabled, String url, String clientId, String username, String password) {
}
