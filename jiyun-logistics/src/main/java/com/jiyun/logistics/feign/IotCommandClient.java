package com.jiyun.logistics.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * jiyun-iot 指令发布客户端：面单内容经 IoT 服务推送到 OLED 显示设备
 */
@FeignClient(name = "jiyun-iot-service", contextId = "iotCommandClient")
public interface IotCommandClient {
	
	@PostMapping("/iot/command/publish")
	FeignResult<Boolean> publish(@RequestBody CommandPublishRequest request);
	
	record CommandPublishRequest(String topic, String payload) {
	}
}
