package com.jiyun.order.domain.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class OrderDetailsVO extends OrderVO {
	/**
	 * 订单下的包裹明细
	 */
	private List<ParcelVO> parcels;
}
