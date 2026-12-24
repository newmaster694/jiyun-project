package com.jiyun.iot.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.iot.dao.IotDeviceMapper;
import com.jiyun.iot.domain.dto.DeviceDTO;
import com.jiyun.iot.domain.dto.DeviceHeartbeatDTO;
import com.jiyun.iot.domain.dto.QueryDeviceDTO;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.domain.enums.DeviceRunStatus;
import com.jiyun.iot.domain.enums.DeviceType;
import com.jiyun.iot.service.IIotDeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@RequiredArgsConstructor
@Service
public class IotDeviceServiceImpl implements IIotDeviceService {
	
	private final IotDeviceMapper iotDeviceMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void createDevice(DeviceDTO deviceDTO) {
		checkDeviceUnique(deviceDTO.deviceCode(), null);
		
		IotDevice device = BeanUtil.copyProperties(deviceDTO, IotDevice.class, "deviceType", "runStatus");
		//通过枚举校验设备类型合法性
		device.setDeviceType(DeviceType.of(deviceDTO.deviceType()));
		
		device.setOnlineStatus((byte) 0);
		device.setRunStatus(deviceDTO.runStatus() == null ? DeviceRunStatus.NORMAL : checkRunStatus(deviceDTO.runStatus()));
		device.setDeleted(false);
		
		iotDeviceMapper.insert(device);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateDevice(DeviceDTO deviceDTO) {
		getExisting(deviceDTO.id());
		checkDeviceUnique(deviceDTO.deviceCode(), deviceDTO.id());
		
		IotDevice device = BeanUtil.copyProperties(deviceDTO, IotDevice.class, "deviceType", "runStatus");
		
		//通过枚举校验设备类型合法性
		device.setDeviceType(DeviceType.of(deviceDTO.deviceType()));
		device.setRunStatus(deviceDTO.runStatus() == null ? null : checkRunStatus(deviceDTO.runStatus()));
		
		//在线状态由心跳维护，不接受前端直接修改
		device.setOnlineStatus(null);
		device.setLastOnlineAt(null);
		
		iotDeviceMapper.updateById(device);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeDevices(List<Long> ids) {
		iotDeviceMapper.deleteByIds(ids);
	}
	
	@Override
	public PageResult<IotDevice> getDevicePage(Integer number, Integer limit, QueryDeviceDTO condition) {
		LambdaQueryWrapper<IotDevice> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.deviceCode()), IotDevice::getDeviceCode, condition.deviceCode())
				.like(StrUtil.isNotBlank(condition.deviceName()), IotDevice::getDeviceName, condition.deviceName())
				.eq(condition.deviceType() != null, IotDevice::getDeviceType, condition.deviceType())
				.eq(condition.warehouseId() != null, IotDevice::getWarehouseId, condition.warehouseId())
				.eq(condition.onlineStatus() != null, IotDevice::getOnlineStatus, condition.onlineStatus())
				.eq(condition.runStatus() != null, IotDevice::getRunStatus, condition.runStatus())
				.orderByDesc(IotDevice::getId);
		
		Page<IotDevice> page = iotDeviceMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public IotDevice getDeviceDetails(Long id) {
		return getExisting(id);
	}
	
	@Override
	public Long getDeviceWarehouseId(Long id) {
		if (id == null) {
			return null;
		}
		IotDevice device = iotDeviceMapper.selectById(id);
		return device == null ? null : device.getWarehouseId();
	}
	
	@Override
	public void changeRunStatus(Long id, Byte runStatus) {
		IotDevice device = getExisting(id);
		device.setRunStatus(checkRunStatus(runStatus));
		iotDeviceMapper.updateById(device);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void heartbeat(DeviceHeartbeatDTO deviceHeartbeatDTO) {
		LambdaQueryWrapper<IotDevice> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(IotDevice::getDeviceCode, deviceHeartbeatDTO.deviceCode());
		
		IotDevice device = iotDeviceMapper.selectOne(queryWrapper);
		if (device == null) {
			throw new ServiceException("设备未登记：" + deviceHeartbeatDTO.deviceCode());
		}
		
		IotDevice update = new IotDevice();
		update.setId(device.getId());
		update.setOnlineStatus((byte) 1);
		update.setLastOnlineAt(LocalDateTime.now());
		iotDeviceMapper.updateById(update);
	}
	
	/**
	 * 校验设备编号唯一，更新场景排除自身
	 */
	private void checkDeviceUnique(String deviceCode, Long excludeId) {
		LambdaQueryWrapper<IotDevice> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(IotDevice::getDeviceCode, deviceCode)
				.ne(excludeId != null, IotDevice::getId, excludeId);
		
		if (iotDeviceMapper.exists(queryWrapper)) {
			throw new ServiceException("设备编号已存在，请重新输入");
		}
	}
	
	private IotDevice getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("设备id不能为空");
		}
		IotDevice device = iotDeviceMapper.selectById(id);
		if (device == null) {
			throw new ServiceException("设备不存在或者已被删除");
		}
		return device;
	}
	
	private DeviceRunStatus checkRunStatus(Byte runStatus) {
		return DeviceRunStatus.of(runStatus);
	}
}
