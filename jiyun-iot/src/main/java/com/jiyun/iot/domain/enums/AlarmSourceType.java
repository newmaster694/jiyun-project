package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 告警源类型（alarm_rule.source_type / alarm_record.source_type）
 */
@Getter
@RequiredArgsConstructor
public enum AlarmSourceType {
	
	ENV((byte) 1, "环境"),
	WEIGHT((byte) 2, "称重"),
	SORT((byte) 3, "分拣"),
	STOCK((byte) 4, "库存"),
	DEVICE_OFFLINE((byte) 5, "设备离线"),
	PERFORMANCE((byte) 6, "绩效");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static AlarmSourceType of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的告警源类型：" + code));
	}
}
