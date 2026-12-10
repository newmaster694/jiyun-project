package com.jiyun.iot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.iot.dao.IotDeviceMapper;
import com.jiyun.iot.dao.IotEnvDataMapper;
import com.jiyun.iot.domain.dto.EnvReportDTO;
import com.jiyun.iot.domain.dto.QueryEnvDataDTO;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.domain.entity.IotEnvData;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.service.IAlarmEngine;
import com.jiyun.iot.service.IIotEnvDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class IotEnvDataServiceImpl implements IIotEnvDataService {
	
	private final IotEnvDataMapper iotEnvDataMapper;
	private final IotDeviceMapper iotDeviceMapper;
	private final IAlarmEngine alarmEngine;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long report(EnvReportDTO envReportDTO) {
		IotDevice device = iotDeviceMapper.selectById(envReportDTO.deviceId());
		if (device == null) {
			throw new ServiceException("上报设备不存在：" + envReportDTO.deviceId());
		}
		
		//数据到达即视为在线
		IotDevice onlineUpdate = new IotDevice();
		onlineUpdate.setId(device.getId());
		onlineUpdate.setOnlineStatus((byte) 1);
		onlineUpdate.setLastOnlineAt(LocalDateTime.now());
		iotDeviceMapper.updateById(onlineUpdate);
		
		IotEnvData data = new IotEnvData();
		data.setDeviceId(device.getId());
		data.setWarehouseId(device.getWarehouseId());
		data.setTemperature(envReportDTO.temperature());
		data.setHumidity(envReportDTO.humidity());
		data.setSmoke(envReportDTO.smoke());
		data.setLight(envReportDTO.light());
		data.setAbnormal(Boolean.TRUE.equals(envReportDTO.abnormal()));
		data.setDeviceTime(envReportDTO.deviceTime() == null ? LocalDateTime.now() : envReportDTO.deviceTime());
		iotEnvDataMapper.insert(data);
		
		//告警评估（任务书 2.1-(3)：超过阈值触发告警与联动控制）
		Map<String, BigDecimal> metrics = new HashMap<>();
		putIfNotNull(metrics, "temperature", envReportDTO.temperature());
		putIfNotNull(metrics, "humidity", envReportDTO.humidity());
		if (envReportDTO.smoke() != null) {
			metrics.put("smoke", BigDecimal.valueOf(envReportDTO.smoke()));
		}
		if (envReportDTO.light() != null) {
			metrics.put("light", BigDecimal.valueOf(envReportDTO.light()));
		}
		
		alarmEngine.evaluate(AlarmSourceType.ENV, metrics, device.getId(), device.getWarehouseId(), data.getId());
		return data.getId();
	}
	
	@Override
	public List<IotEnvData> getLatestByWarehouse(Long warehouseId) {
		//先取每个设备的最新记录id，再回表查询
		QueryWrapper<IotEnvData> maxIdWrapper = new QueryWrapper<>();
		maxIdWrapper.select("max(id) as id").groupBy("device_id");
		List<Object> latestIds = iotEnvDataMapper.selectObjs(maxIdWrapper);
		
		if (latestIds.isEmpty()) {
			return List.of();
		}
		
		LambdaQueryWrapper<IotEnvData> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(IotEnvData::getId, latestIds)
				.eq(warehouseId != null, IotEnvData::getWarehouseId, warehouseId)
				.orderByAsc(IotEnvData::getDeviceId);
		return iotEnvDataMapper.selectList(queryWrapper);
	}
	
	@Override
	public PageResult<IotEnvData> getEnvPage(Integer number, Integer limit, QueryEnvDataDTO condition) {
		LambdaQueryWrapper<IotEnvData> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.deviceId() != null, IotEnvData::getDeviceId, condition.deviceId())
				.eq(condition.warehouseId() != null, IotEnvData::getWarehouseId, condition.warehouseId())
				.eq(condition.abnormal() != null, IotEnvData::getAbnormal, condition.abnormal())
				.ge(condition.beginTime() != null, IotEnvData::getDeviceTime, condition.beginTime())
				.le(condition.endTime() != null, IotEnvData::getDeviceTime, condition.endTime())
				.orderByDesc(IotEnvData::getId);
		
		Page<IotEnvData> page = iotEnvDataMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	private void putIfNotNull(Map<String, BigDecimal> metrics, String key, BigDecimal value) {
		if (value != null) {
			metrics.put(key, value);
		}
	}
}
