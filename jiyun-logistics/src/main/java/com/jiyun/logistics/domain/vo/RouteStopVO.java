package com.jiyun.logistics.domain.vo;

import com.jiyun.logistics.domain.enums.RouteStopStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class RouteStopVO {
	private Long id;
	private Long planId;
	private Integer seq;
	private Long orderId;
	private String address;
	private BigDecimal longitude;
	private BigDecimal latitude;
	private BigDecimal distance;
	private LocalDateTime eta;
	private LocalDateTime actualArriveAt;
	private RouteStopStatus status;

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
