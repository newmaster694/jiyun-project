package com.jiyun.iot.feign;

import com.jiyun.iot.feign.dto.FeignResult;
import com.jiyun.iot.feign.dto.InboundReportRequest;
import com.jiyun.iot.feign.dto.SortTaskHandleRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * jiyun-warehouse 客户端：MQTT 上报的入库质检/分拣结果转发到仓库服务
 */
@FeignClient(name = "jiyun-warehouse-service", contextId = "warehouseClient")
public interface WarehouseClient {
	
	@PostMapping("/wms/inbound/report")
	FeignResult<Long> reportInbound(@RequestBody InboundReportRequest request);
	
	@PutMapping("/wms/sort/task/start")
	FeignResult<Void> startSortTask(@RequestBody SortTaskHandleRequest request);
	
	@PutMapping("/wms/sort/task/finish")
	FeignResult<Void> finishSortTask(@RequestBody SortTaskHandleRequest request);
	
	@PutMapping("/wms/sort/task/jam")
	FeignResult<Void> jamSortTask(@RequestBody SortTaskHandleRequest request);
}
