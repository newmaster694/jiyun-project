package com.jiyun.iot.mqtt;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.jiyun.iot.domain.dto.EnvReportDTO;
import com.jiyun.iot.feign.dto.InboundReportRequest;
import com.jiyun.iot.feign.dto.SortTaskHandleRequest;
import com.jiyun.iot.feign.WarehouseClient;
import com.jiyun.iot.service.iot.IotEnvDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

/**
 * MQTT 上行消息路由（任务书 2.5-(2)）：
 * <ul>
 *   <li>warehouse/env/{nodeId} → 环境数据落库 + 告警评估</li>
 *   <li>warehouse/inbound/{deviceId} → Feign 转发 warehouse 入库质检</li>
 *   <li>sort/result/{deviceId} → Feign 回传 warehouse 分拣结果（成功/卡货）</li>
 * </ul>
 */
@Slf4j
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")
public class MqttInboundRouter {
	
	private final IotEnvDataService iotEnvDataService;
	private final WarehouseClient warehouseClient;
	
	@ServiceActivator(inputChannel = MqttConfig.INBOUND_CHANNEL)
	public void handleMessage(Message<?> message) {
		String topic = String.valueOf(message.getHeaders().get(MqttHeaders.RECEIVED_TOPIC));
		String payload = message.getPayload().toString();
		
		try {
			if (topic.startsWith(MqttTopics.ENV_REPORT_PREFIX)) {
				//环境感知处理分支
				handleEnvReport(topic, payload);
			} else if (topic.startsWith(MqttTopics.INBOUND_REPORT_PREFIX)) {
				//商品入站处理分支
				handleInboundReport(topic, payload);
			} else if (topic.startsWith(MqttTopics.SORT_RESULT_PREFIX)) {
				//商品分拣处理分支
				handleSortResult(payload);
			} else {
				log.warn("未识别的MQTT主题：{}", topic);
			}
		} catch (Exception e) {
			//单条消息处理失败不中断订阅流
			log.error("MQTT消息处理失败：topic={}，payload={}", topic, payload, e);
		}
	}
	
	private void handleEnvReport(String topic, String payload) {
		Long deviceId = parseNodeId(topic, MqttTopics.ENV_REPORT_PREFIX);
		JSONObject json = JSONUtil.parseObj(payload);
		
		EnvReportDTO dto = new EnvReportDTO(deviceId,
				json.getBigDecimal("temperature"),
				json.getBigDecimal("humidity"),
				json.getInt("smoke"),
				json.getInt("light"),
				json.getLocalDateTime("deviceTime", null),
				json.getBool("abnormal"));
		
		iotEnvDataService.report(dto);
	}
	
	private void handleInboundReport(String topic, String payload) {
		Long deviceId = parseNodeId(topic, MqttTopics.INBOUND_REPORT_PREFIX);
		JSONObject json = JSONUtil.parseObj(payload);
		
		InboundReportRequest request = new InboundReportRequest(deviceId,
				json.getStr("rfidTag"),
				json.getBigDecimal("weight"),
				json.getLocalDateTime("deviceTime", null),
				json.getLong("parcelId"),
				json.getLong("orderId"),
				json.getBigDecimal("declaredWeight"));
		
		warehouseClient.reportInbound(request);
	}
	
	private void handleSortResult(String payload) {
		JSONObject json = JSONUtil.parseObj(payload);
		Long taskId = json.getLong("taskId");
		boolean success = Boolean.TRUE.equals(json.getBool("success"));
		String reason = json.getStr("reason");
		
		SortTaskHandleRequest request = new SortTaskHandleRequest(taskId, reason);
		if (success) {
			warehouseClient.finishSortTask(request);
		} else {
			warehouseClient.jamSortTask(request);
		}
	}
	
	private Long parseNodeId(String topic, String prefix) {
		String nodeId = topic.substring(prefix.length());
		try {
			return Long.parseLong(nodeId);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("MQTT主题中的设备id非法：" + nodeId);
		}
	}
}
