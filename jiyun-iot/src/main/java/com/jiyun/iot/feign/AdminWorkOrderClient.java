package com.jiyun.iot.feign;

import com.jiyun.iot.feign.dto.FeignResult;
import com.jiyun.iot.feign.dto.TriggerWorkOrderRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * jiyun-admin 工单触发客户端：紧急告警升级生成异常工单（任务书 2.8-(1)）
 */
@FeignClient(name = "jiyun-admin-service", contextId = "adminWorkOrderClient")
public interface AdminWorkOrderClient {
	
	@PostMapping("/work/order/trigger")
	FeignResult<List<Long>> triggerByRules(@RequestBody TriggerWorkOrderRequest request);
}
