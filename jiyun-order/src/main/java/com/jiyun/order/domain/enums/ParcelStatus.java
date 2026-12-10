package com.jiyun.order.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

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
	
	private final byte code;
	private final String desc;
	
	public static ParcelStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的包裹状态：" + code));
	}
}
