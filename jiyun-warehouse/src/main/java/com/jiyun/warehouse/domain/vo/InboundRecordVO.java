package com.jiyun.warehouse.domain.vo;

import com.jiyun.warehouse.domain.enums.InboundMatchStatus;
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
	private InboundMatchStatus matchStatus;
	private BigDecimal weightDeviation;
	private LocalDateTime deviceTime;
	private LocalDateTime createTime;

	/**
	 * 匹配状态中文描述
	 */
	public String getMatchStatusDesc() {
		return matchStatus == null ? null : matchStatus.getDesc();
	}
}
