package com.jiyun.iot.configuration;

import cn.dev33.satoken.same.SaSameUtil;
import cn.hutool.core.util.StrUtil;
import com.jiyun.common.security.StpKit;
import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Feign 调用凭证配置：转发当前请求的用户 token（如有）并附加 Same-Token，
 * 使被调方"登录用户或 Same-Token 任一凭证"的校验都能通过
 */
@Configuration
@EnableConfigurationProperties({MqttProperties.class, NotifyProperties.class})
public class FeignConfig {
	
	@Bean
	public RequestInterceptor jiyunFeignAuthInterceptor() {
		return template -> {
			ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			if (attributes != null) {
				String token = attributes.getRequest().getHeader(StpKit.SYS_USER.getTokenName());
				if (StrUtil.isNotBlank(token)) {
					template.header(StpKit.SYS_USER.getTokenName(), token);
				}
			}
			template.header(SaSameUtil.SAME_TOKEN, SaSameUtil.getToken());
		};
	}
}
