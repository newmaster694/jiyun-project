package com.jiyun.warehouse.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 库位状态（wms_location.status）
 */
@Getter
@RequiredArgsConstructor
public enum LocationStatus {
	
	FREE((byte) 0, "空闲"),
	OCCUPIED((byte) 1, "占用"),
	LOCKED((byte) 2, "锁定"),
	DISABLED((byte) 3, "禁用");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static LocationStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的库位状态：" + code));
	}
}
