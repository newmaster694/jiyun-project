package com.jiyun.iot.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jiyun.iot.dao.IotDeviceMapper;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.service.alarm.AlarmEngine;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 设备离线巡检：超过配置时长未收到心跳/上报的在线设备置为离线，
 * 并触发"设备离线"告警评估（任务书 2.1-(4)：离线监测；告警源 5）
 */
@Slf4j
@Component
public class DeviceOfflineChecker {
	
	@Resource
	private IotDeviceMapper iotDeviceMapper;
	@Resource
	private AlarmEngine alarmEngine;
	
	@Value("${iot.device.offline-seconds:30}")
	private long offlineSeconds;
	
	@Scheduled(fixedDelay = 60_000)//这里采用的是固定延时，每分钟触发一次下线检查
	public void checkOffline() {
		LocalDateTime threshold = LocalDateTime.now().minusSeconds(offlineSeconds);
		
		LambdaQueryWrapper<IotDevice> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(IotDevice::getOnlineStatus, (byte) 1)
				.isNotNull(IotDevice::getLastOnlineAt)
				.lt(IotDevice::getLastOnlineAt, threshold);
		List<IotDevice> timeoutDevices = iotDeviceMapper.selectList(queryWrapper);
		
		for (IotDevice device : timeoutDevices) {
			//CAS 置离线，避免与并发心跳互相覆盖
			LambdaUpdateWrapper<IotDevice> updateWrapper = new LambdaUpdateWrapper<>();
			updateWrapper.eq(IotDevice::getId, device.getId())
					.eq(IotDevice::getOnlineStatus, (byte) 1)
					.set(IotDevice::getOnlineStatus, (byte) 0);
			
			if (iotDeviceMapper.update(null, updateWrapper) > 0) {
				log.info("设备[{}]超过{}秒未上报，已置为离线", device.getDeviceCode(), offlineSeconds);
				alarmEngine.evaluate(AlarmSourceType.DEVICE_OFFLINE, Map.of("offline", BigDecimal.ONE),
						device.getId(), device.getWarehouseId(), null);
			}
		}
	}
}
