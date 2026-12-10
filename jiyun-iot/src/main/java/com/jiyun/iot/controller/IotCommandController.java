package com.jiyun.iot.controller;

import com.jiyun.common.model.Result;
import com.jiyun.iot.domain.dto.CommandPublishDTO;
import com.jiyun.iot.mqtt.MqttCommandPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MQTT 指令发布内部接口（服务间调用，登录用户或 Same-Token 凭证）：
 * 供 warehouse 等服务把业务指令经本服务发布到 EMQX
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/command")
public class IotCommandController {
	
	private final MqttCommandPublisher mqttCommandPublisher;
	
	/**
	 * 发布 MQTT 指令
	 *
	 * @return 是否真实下发成功（MQTT 通道未启用为 false）
	 */
	@PostMapping("/publish")
	public Result<Boolean> publish(@RequestBody @Validated CommandPublishDTO commandPublishDTO) {
		boolean published = mqttCommandPublisher.publish(commandPublishDTO.topic(), commandPublishDTO.payload());
		return Result.success(published ? "发布成功" : "MQTT通道未启用，指令未下发", published);
	}
}
