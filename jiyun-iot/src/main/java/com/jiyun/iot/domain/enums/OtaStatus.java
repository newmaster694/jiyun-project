package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * OTA 升级状态（iot_device_ota.status）
 */
@Getter
@RequiredArgsConstructor
public enum OtaStatus {
	
	PENDING((byte) 0, "待下发"),
	ISSUED((byte) 1, "已下发"),
	UPGRADING((byte) 2, "升级中"),
	SUCCESS((byte) 3, "成功"),
	FAILED((byte) 4, "失败");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static OtaStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的OTA状态：" + code));
	}
}
