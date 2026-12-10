package com.jiyun.iot.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 告警通知渠道（alarm_rule.notify_channels，逗号分隔存储）
 */
@Getter
@RequiredArgsConstructor
public enum NotifyChannel {
	
	/**
	 * 站内信
	 */
	SITE("站内信"),
	/**
	 * 邮件
	 */
	EMAIL("邮件"),
	/**
	 * 短信
	 */
	SMS("短信"),
	/**
	 * 现场声光蜂鸣器（经 MQTT 联动控制）
	 */
	BUZZER("声光报警");
	
	private final String desc;
	
	public static NotifyChannel of(String name) {
		return Arrays.stream(values())
				.filter(item -> item.name().equals(name))
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的通知渠道：" + name));
	}
}
