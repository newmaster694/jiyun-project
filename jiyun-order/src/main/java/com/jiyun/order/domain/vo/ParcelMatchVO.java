package com.jiyun.order.domain.vo;

import com.jiyun.order.domain.enums.ParcelStatus;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/**
 * RFID 匹配结果（服务间内部接口返回，warehouse 入库质检自动匹配用）
 */
@Data
@AllArgsConstructor
public class ParcelMatchVO {
	private Long parcelId;
	private Long orderId;
	private String parcelNo;
	private String rfidTag;
	/**
	 * 申报重量，warehouse 据此计算偏差
	 */
	private BigDecimal declaredWeight;
	private ParcelStatus status;
}
