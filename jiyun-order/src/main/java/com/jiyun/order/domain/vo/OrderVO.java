package com.jiyun.order.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVO {
	private Long id;
	private String orderNo;
	private Long customerId;
	private Long warehouseId;
	private String receiverName;
	private String receiverPhone;
	private String receiverAddress;
	private BigDecimal receiverLng;
	private BigDecimal receiverLat;
	private BigDecimal declaredWeight;
	private BigDecimal totalAmount;
	private Byte status;
	/**
	 * 状态中文描述
	 */
	private String statusDesc;
	/**
	 * 包裹数量
	 */
	private Long parcelCount;
	private Long auditUserId;
	private LocalDateTime auditTime;
	private LocalDateTime signTime;
	private String remark;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
}
