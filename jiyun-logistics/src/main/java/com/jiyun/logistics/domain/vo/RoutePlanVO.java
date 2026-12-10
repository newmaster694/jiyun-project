package com.jiyun.logistics.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class RoutePlanVO {
	private Long id;
	private String planNo;
	private Long warehouseId;
	private Long riderId;
	private String riderName;
	private Long vehicleId;
	private String vehiclePlateNo;
	private String algorithm;
	private Byte triggerSource;
	private Long deviceId;
	private BigDecimal totalDistance;
	private Integer totalDuration;
	private BigDecimal totalWeight;
	private Byte status;
	/**
	 * 状态中文描述
	 */
	private String statusDesc;
	/**
	 * 途经点数量
	 */
	private Long stopCount;
	private LocalDateTime startedAt;
	private LocalDateTime finishedAt;
	private LocalDateTime createTime;
}
