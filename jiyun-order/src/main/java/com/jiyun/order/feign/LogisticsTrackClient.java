package com.jiyun.order.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.LocalDateTime;

/**
 * jiyun-logistics 轨迹上报客户端：包裹状态推进时同步物流轨迹（任务书 2.5-(1)）
 */
@FeignClient(name = "jiyun-logistics-service", contextId = "logisticsTrackClient")
public interface LogisticsTrackClient {
	
	@PostMapping("/logistics/track/internal/report")
	FeignResult<Long> report(@RequestBody TrackReportRequest request);
	
	/**
	 * 与 logistics 服务的 TrackReportDTO 对齐
	 */
	record TrackReportRequest(Long parcelId, Long orderId, String node, String nodeDesc,
	                          Long warehouseId, Long deviceId, Long operatorId, String operatorName,
	                          String locationDesc, LocalDateTime trackTime) {
	}
}
