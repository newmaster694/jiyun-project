package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 设备运行状态（iot_device.run_status）
 */
@Getter
@RequiredArgsConstructor
public enum DeviceRunStatus {
	
	NORMAL((byte) 1, "正常"),
	FAULT((byte) 2, "故障"),
	MAINTENANCE((byte) 3, "维护");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static DeviceRunStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的设备运行状态：" + code));
	}
}
