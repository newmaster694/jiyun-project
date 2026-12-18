package com.jiyun.warehouse.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 出入库流水类型（wms_stock_record.type）
 */
@Getter
@RequiredArgsConstructor
public enum StockRecordType {
	
	INBOUND((byte) 1, "入库", 1),
	OUTBOUND((byte) 2, "出库", -1),
	TRANSFER((byte) 3, "移库", 0),
	ADJUST((byte) 4, "盘点调整", 0);
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	/**
	 * 数量方向：入库+1，出库-1，移库/盘点由调用方按实际差值处理
	 */
	private final int direction;
}
