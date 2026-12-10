package com.jiyun.iot.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 告警通知收件人配置（EMAIL/SMS 渠道）
 */
@ConfigurationProperties(prefix = "iot.notify")
public record NotifyProperties(List<String> emails, List<String> phones) {
}
