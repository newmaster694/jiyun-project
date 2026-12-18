package com.jiyun.logistics.domain.vo;

import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import com.jiyun.logistics.domain.enums.RoutePlanStatus;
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
	private RouteAlgorithm algorithm;
	private Byte triggerSource;
	private Long deviceId;
	private BigDecimal totalDistance;
	private Integer totalDuration;
	private BigDecimal totalWeight;
	private RoutePlanStatus status;
	/**
	 * 途经点数量
	 */
	private Long stopCount;
	private LocalDateTime startedAt;
	private LocalDateTime finishedAt;
	private LocalDateTime createTime;

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
