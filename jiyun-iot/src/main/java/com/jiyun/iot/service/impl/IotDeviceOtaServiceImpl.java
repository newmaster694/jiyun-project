package com.jiyun.iot.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.StpKit;
import com.jiyun.iot.dao.IotDeviceMapper;
import com.jiyun.iot.dao.IotDeviceOtaMapper;
import com.jiyun.iot.domain.dto.OtaCreateDTO;
import com.jiyun.iot.domain.dto.OtaReportDTO;
import com.jiyun.iot.domain.dto.QueryOtaDTO;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.domain.entity.IotDeviceOta;
import com.jiyun.iot.domain.enums.OtaStatus;
import com.jiyun.iot.mqtt.MqttCommandPublisher;
import com.jiyun.iot.mqtt.MqttTopics;
import com.jiyun.iot.service.IIotDeviceOtaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
@Service
public class IotDeviceOtaServiceImpl implements IIotDeviceOtaService {
	
	/**
	 * 允许回报进度的前置状态
	 */
	private static final Set<OtaStatus> REPORTABLE_FROM = Set.of(OtaStatus.ISSUED, OtaStatus.UPGRADING);
	
	private final IotDeviceOtaMapper iotDeviceOtaMapper;
	private final IotDeviceMapper iotDeviceMapper;
	private final MqttCommandPublisher mqttCommandPublisher;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createOta(OtaCreateDTO otaCreateDTO) {
		IotDevice device = iotDeviceMapper.selectById(otaCreateDTO.deviceId());
		if (device == null) {
			throw new ServiceException("设备不存在或者已被删除");
		}
		
		IotDeviceOta ota = new IotDeviceOta();
		ota.setDeviceId(otaCreateDTO.deviceId());
		ota.setTargetVer(otaCreateDTO.targetVer());
		ota.setFirmwareUrl(otaCreateDTO.firmwareUrl());
		ota.setCmdTopic(MqttTopics.otaCmd(otaCreateDTO.deviceId()));
		ota.setStatus(OtaStatus.PENDING.getCode());
		ota.setOperatorId(currentUserId());
		
		iotDeviceOtaMapper.insert(ota);
		return ota.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void issueOta(Long id) {
		IotDeviceOta ota = getExisting(id);
		if (ota.getStatus() != OtaStatus.PENDING.getCode()) {
			throw new ServiceException("只有待下发状态的升级任务可以下发");
		}
		
		Map<String, Object> payload = new HashMap<>();
		payload.put("otaId", ota.getId());
		payload.put("targetVer", ota.getTargetVer());
		payload.put("firmwareUrl", ota.getFirmwareUrl());
		
		if (!mqttCommandPublisher.publish(ota.getCmdTopic(), JSONUtil.toJsonStr(payload))) {
			throw new ServiceException("MQTT 通道未启用，无法下发升级指令");
		}
		
		ota.setStatus(OtaStatus.ISSUED.getCode());
		ota.setIssuedAt(LocalDateTime.now());
		iotDeviceOtaMapper.updateById(ota);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void report(OtaReportDTO otaReportDTO) {
		IotDeviceOta ota = getExisting(otaReportDTO.otaId());
		
		OtaStatus current = OtaStatus.of(ota.getStatus());
		OtaStatus target = OtaStatus.of(otaReportDTO.status());
		if (!REPORTABLE_FROM.contains(current)) {
			throw new ServiceException("当前OTA状态[" + current.getDesc() + "]不接受进度回报");
		}
		
		ota.setStatus(target.getCode());
		if (target == OtaStatus.SUCCESS || target == OtaStatus.FAILED) {
			ota.setFinishedAt(LocalDateTime.now());
		}
		if (target == OtaStatus.FAILED) {
			ota.setFailReason(otaReportDTO.failReason());
		}
		iotDeviceOtaMapper.updateById(ota);
		
		//升级成功后同步设备当前固件版本
		if (target == OtaStatus.SUCCESS) {
			IotDevice device = new IotDevice();
			device.setId(ota.getDeviceId());
			device.setFirmwareVer(ota.getTargetVer());
			iotDeviceMapper.updateById(device);
		}
	}
	
	@Override
	public PageResult<IotDeviceOta> getOtaPage(Integer number, Integer limit, QueryOtaDTO condition) {
		LambdaQueryWrapper<IotDeviceOta> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.deviceId() != null, IotDeviceOta::getDeviceId, condition.deviceId())
				.eq(condition.status() != null, IotDeviceOta::getStatus, condition.status())
				.orderByDesc(IotDeviceOta::getId);
		
		Page<IotDeviceOta> page = iotDeviceOtaMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public IotDeviceOta getOtaDetails(Long id) {
		return getExisting(id);
	}
	
	private IotDeviceOta getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("OTA记录id不能为空");
		}
		IotDeviceOta ota = iotDeviceOtaMapper.selectById(id);
		if (ota == null) {
			throw new ServiceException("OTA升级记录不存在");
		}
		return ota;
	}
	
	private Long currentUserId() {
		try {
			return StpKit.SYS_USER.isLogin() ? StpKit.SYS_USER.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
}
