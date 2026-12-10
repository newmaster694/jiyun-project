package com.jiyun.logistics.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;

/**
 * jiyun-order 包裹客户端：发车/签收时联动推进包裹状态（出库→运输→签收）
 */
@FeignClient(name = "jiyun-order-service", contextId = "orderParcelClient")
public interface OrderParcelClient {
	
	@GetMapping("/order/parcel/internal/list-by-order")
	FeignResult<List<ParcelBrief>> listByOrder(@RequestParam("orderId") Long orderId);
	
	@PutMapping("/order/parcel/internal/advance")
	FeignResult<Void> advance(@RequestBody ParcelAdvanceRequest request);
	
	/**
	 * 与 order 服务的 ParcelMatchVO 对齐（仅取所需字段）
	 */
	record ParcelBrief(Long parcelId, Long orderId, String parcelNo, String rfidTag,
	                   BigDecimal declaredWeight, Byte status) {
	}
	
	/**
	 * 与 order 服务的 ParcelAdvanceDTO 对齐，action 为 ParcelAction 枚举名
	 */
	record ParcelAdvanceRequest(Long parcelId, String action, Long locationId, Byte sortChannel) {
	}
}
