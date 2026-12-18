package com.jiyun.order.domain.vo;

import com.jiyun.order.domain.enums.OrderStatus;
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
	private OrderStatus status;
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

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
