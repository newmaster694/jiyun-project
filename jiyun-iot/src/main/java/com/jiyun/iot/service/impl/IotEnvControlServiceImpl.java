package com.jiyun.iot.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.model.PageResult;
import com.jiyun.iot.dao.IotEnvControlLogMapper;
import com.jiyun.iot.domain.dto.QueryControlLogDTO;
import com.jiyun.iot.domain.entity.IotEnvControlLog;
import com.jiyun.iot.domain.enums.ControlType;
import com.jiyun.iot.mqtt.MqttCommandPublisher;
import com.jiyun.iot.mqtt.MqttTopics;
import com.jiyun.iot.service.IIotEnvControlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class IotEnvControlServiceImpl implements IIotEnvControlService {
	
	private final IotEnvControlLogMapper iotEnvControlLogMapper;
	private final MqttCommandPublisher mqttCommandPublisher;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public boolean executeControl(Long deviceId, Long envDataId, ControlType controlType, String triggerReason) {
		if (deviceId == null) {
			log.warn("联动控制缺少设备id，跳过下发：{} {}", controlType.getDesc(), triggerReason);
			return false;
		}
		
		Map<String, Object> payload = new HashMap<>();
		payload.put("controlType", controlType.getCode());
		payload.put("action", controlType.name());
		payload.put("desc", controlType.getDesc());
		payload.put("reason", triggerReason == null ? "" : triggerReason);
		payload.put("timestamp", LocalDateTime.now().toString());
		
		boolean published = mqttCommandPublisher.publish(MqttTopics.envControl(deviceId), JSONUtil.toJsonStr(payload));
		
		IotEnvControlLog controlLog = new IotEnvControlLog();
		controlLog.setDeviceId(deviceId);
		controlLog.setEnvDataId(envDataId);
		controlLog.setControlType(controlType.getCode());
		controlLog.setTriggerReason(triggerReason);
		controlLog.setResult(published);
		iotEnvControlLogMapper.insert(controlLog);
		
		return published;
	}
	
	@Override
	public PageResult<IotEnvControlLog> getLogPage(Integer number, Integer limit, QueryControlLogDTO condition) {
		LambdaQueryWrapper<IotEnvControlLog> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.deviceId() != null, IotEnvControlLog::getDeviceId, condition.deviceId())
				.eq(condition.controlType() != null, IotEnvControlLog::getControlType, condition.controlType())
				.ge(condition.beginTime() != null, IotEnvControlLog::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, IotEnvControlLog::getCreateTime, condition.endTime())
				.orderByDesc(IotEnvControlLog::getId);
		
		Page<IotEnvControlLog> page = iotEnvControlLogMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
