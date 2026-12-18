package com.jiyun.order.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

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
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	/**
	 * 是否为终态（已签收/已取消）
	 */
	public boolean isFinal() {
		return this == SIGNED || this == CANCELED;
	}
}
