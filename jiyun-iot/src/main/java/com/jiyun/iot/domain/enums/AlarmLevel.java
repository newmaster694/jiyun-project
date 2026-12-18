package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 告警级别（alarm_rule.alarm_level）
 */
@Getter
@RequiredArgsConstructor
public enum AlarmLevel {
	
	URGENT((byte) 1, "紧急"),
	IMPORTANT((byte) 2, "重要"),
	INFO((byte) 3, "提示");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static AlarmLevel of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的告警级别：" + code));
	}
}
