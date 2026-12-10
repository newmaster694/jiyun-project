package com.jiyun.warehouse.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * jiyun-iot 指令发布客户端：分拣指令经 IoT 服务发布到 EMQX（sort/cmd/{deviceId}）
 */
@FeignClient(name = "jiyun-iot-service", contextId = "iotCommandClient")
public interface IotCommandClient {
	
	@PostMapping("/iot/command/publish")
	FeignResult<Boolean> publish(@RequestBody CommandPublishRequest request);
	
	/**
	 * 与 iot 服务的 CommandPublishDTO 对齐
	 */
	record CommandPublishRequest(String topic, String payload) {
	}
}
