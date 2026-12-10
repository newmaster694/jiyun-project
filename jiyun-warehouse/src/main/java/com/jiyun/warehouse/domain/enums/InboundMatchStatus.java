package com.jiyun.warehouse.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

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
	
	private final byte code;
	private final String desc;
	
	public static InboundMatchStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的匹配状态：" + code));
	}
}
