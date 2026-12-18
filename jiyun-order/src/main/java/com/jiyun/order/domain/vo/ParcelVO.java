package com.jiyun.order.domain.vo;

import com.jiyun.order.domain.enums.ParcelStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ParcelVO {
	private Long id;
	private String parcelNo;
	private Long orderId;
	private String rfidTag;
	private BigDecimal declaredWeight;
	private BigDecimal actualWeight;
	private BigDecimal weightDeviation;
	private Boolean weightAbnormal;
	private String goodsName;
	private String category;
	private ParcelStatus status;
	private Long locationId;
	private Byte sortChannel;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
