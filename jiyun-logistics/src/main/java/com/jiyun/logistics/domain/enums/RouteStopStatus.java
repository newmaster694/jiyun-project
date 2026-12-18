package com.jiyun.logistics.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 途经点状态（lgt_route_stop.status）
 */
@Getter
@RequiredArgsConstructor
public enum RouteStopStatus {
	
	PENDING((byte) 0, "待配送"),
	ARRIVED((byte) 1, "已到达"),
	SIGNED((byte) 2, "已签收"),
	ABNORMAL((byte) 3, "异常");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	/**
	 * 是否为终态（已签收/异常）
	 */
	public boolean isFinal() {
		return this == SIGNED || this == ABNORMAL;
	}
}
