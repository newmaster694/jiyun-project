package com.jiyun.order.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 订单状态（order.status）
 */
@Getter
@RequiredArgsConstructor
public enum OrderStatus {
	
	PENDING_AUDIT((byte) 0, "待审核"),
	AUDITED((byte) 1, "已审核"),
	WAREHOUSED((byte) 2, "已入库"),
	SORTING((byte) 3, "分拣中"),
	DISPATCHED((byte) 4, "已出库"),
	IN_TRANSIT((byte) 5, "运输中"),
	SIGNED((byte) 6, "已签收"),
	CANCELED((byte) 7, "已取消");
	
	private final byte code;
	private final String desc;
	
	public static OrderStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的订单状态：" + code));
	}
	
	/**
	 * 是否为终态（已签收/已取消）
	 */
	public boolean isFinal() {
		return this == SIGNED || this == CANCELED;
	}
}
