package com.jiyun.logistics.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 骑手工作状态（lgt_rider.work_status）
 */
@Getter
@RequiredArgsConstructor
public enum RiderWorkStatus {
	
	FREE((byte) 0, "空闲"),
	DELIVERING((byte) 1, "配送中"),
	RESTING((byte) 2, "休息");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static RiderWorkStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的骑手工作状态：" + code));
	}
}
