package com.jiyun.order.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 包裹状态（oms_parcel.status）
 */
@Getter
@RequiredArgsConstructor
public enum ParcelStatus {
	
	PENDING_INBOUND((byte) 0, "待入库"),
	INBOUNDED((byte) 1, "已入库"),
	WEIGH_DONE((byte) 2, "称重完成"),
	PENDING_SORT((byte) 3, "待分拣"),
	SORTING((byte) 4, "分拣中"),
	SORTED((byte) 5, "已分拣"),
	DISPATCHED((byte) 6, "已出库"),
	IN_TRANSIT((byte) 7, "运输中"),
	SIGNED((byte) 8, "已签收");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
}
