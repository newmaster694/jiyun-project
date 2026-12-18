package com.jiyun.warehouse.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 入库质检匹配状态（wms_inbound_record.match_status）
 */
@Getter
@RequiredArgsConstructor
public enum InboundMatchStatus {
	
	UNMATCHED((byte) 0, "未匹配"),
	MATCHED((byte) 1, "匹配成功"),
	WEIGHT_ABNORMAL((byte) 2, "重量异常"),
	TAG_NOT_FOUND((byte) 3, "无此标签");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
}
