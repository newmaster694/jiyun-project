package com.jiyun.warehouse.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InboundRecordVO {
	private Long id;
	private Long deviceId;
	private String rfidTag;
	private BigDecimal weight;
	private Long parcelId;
	private Long orderId;
	private Byte matchStatus;
	/**
	 * 匹配状态中文描述
	 */
	private String matchStatusDesc;
	private BigDecimal weightDeviation;
	private LocalDateTime deviceTime;
	private LocalDateTime createTime;
}
