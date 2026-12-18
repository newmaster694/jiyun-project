package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * IoT 设备类型（iot_device.device_type）
 */
@Getter
@RequiredArgsConstructor
public enum DeviceType {
	
	ENV_MONITOR((byte) 1, "环境监测"),
	WEIGHT_RFID((byte) 2, "称重RFID"),
	SORT_EXECUTOR((byte) 3, "分拣执行"),
	ROUTE_BUTTON((byte) 4, "路径按键"),
	SERIAL_TERMINAL((byte) 5, "串口终端"),
	OLED_WAYBILL((byte) 6, "OLED面单");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static DeviceType of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的设备类型：" + code));
	}
}
