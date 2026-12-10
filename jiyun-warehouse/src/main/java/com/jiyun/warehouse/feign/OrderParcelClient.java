package com.jiyun.warehouse.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

/**
 * jiyun-order 包裹客户端：入库质检时按 RFID 自动匹配包裹、称重回写
 */
@FeignClient(name = "jiyun-order-service", contextId = "orderParcelClient")
public interface OrderParcelClient {
	
	@GetMapping("/order/parcel/internal/match-by-rfid")
	FeignResult<ParcelMatchResult> matchByRfid(@RequestParam("rfidTag") String rfidTag);
	
	@PutMapping("/order/parcel/internal/weigh-result")
	FeignResult<Void> weighResult(@RequestBody ParcelWeighRequest request);
	
	@PutMapping("/order/parcel/internal/advance")
	FeignResult<Void> advance(@RequestBody ParcelAdvanceRequest request);
	
	/**
	 * 与 order 服务的 ParcelMatchVO 对齐
	 */
	record ParcelMatchResult(Long parcelId, Long orderId, String parcelNo, String rfidTag,
	                         BigDecimal declaredWeight, Byte status) {
	}
	
	/**
	 * 与 order 服务的 ParcelWeighDTO 对齐
	 */
	record ParcelWeighRequest(Long parcelId, BigDecimal actualWeight, Long locationId) {
	}
	
	/**
	 * 与 order 服务的 ParcelAdvanceDTO 对齐，action 为 ParcelAction 枚举名
	 */
	record ParcelAdvanceRequest(Long parcelId, String action, Long locationId, Byte sortChannel) {
	}
}
