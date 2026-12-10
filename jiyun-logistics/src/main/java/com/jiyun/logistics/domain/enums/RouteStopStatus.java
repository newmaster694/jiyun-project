package com.jiyun.logistics.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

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
	
	private final byte code;
	private final String desc;
	
	public static RouteStopStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的途经点状态：" + code));
	}
	
	/**
	 * 是否为终态（已签收/异常）
	 */
	public boolean isFinal() {
		return this == SIGNED || this == ABNORMAL;
	}
}
