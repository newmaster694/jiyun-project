package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.warehouse.dao.WmsSortChannelMapper;
import com.jiyun.warehouse.domain.dto.SortChannelDTO;
import com.jiyun.warehouse.domain.entity.SortChannel;
import com.jiyun.warehouse.service.DeviceWarehouseResolver;
import com.jiyun.warehouse.service.IWmsSortChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Service
public class WmsSortChannelServiceImpl extends ServiceImpl<WmsSortChannelMapper, SortChannel> implements IWmsSortChannelService {
	
	private final DeviceWarehouseResolver deviceWarehouseResolver;
	
	@Override
	public void createChannel(SortChannelDTO sortChannelDTO) {
		checkDeviceChannelUnique(sortChannelDTO.deviceId(), sortChannelDTO.channelNo(), null);
		
		SortChannel channel = BeanUtil.copyProperties(sortChannelDTO, SortChannel.class);
		channel.setStatus(sortChannelDTO.status() == null ? (byte) 1 : sortChannelDTO.status());
		// 通道的仓库归属由设备决定，不接受前端传值，避免建出跨仓库可见的通道
		channel.setWarehouseId(deviceWarehouseResolver.resolve(sortChannelDTO.deviceId()));
		channel.setDeleted(false);
		
		this.save(channel);
	}
	
	@Override
	public void updateChannel(SortChannelDTO sortChannelDTO) {
		SortChannel existing = this.getById(sortChannelDTO.id());
		if (existing == null) {
			throw new ServiceException("分拣通道不存在或者已被删除");
		}
		checkDeviceChannelUnique(sortChannelDTO.deviceId(), sortChannelDTO.channelNo(), existing.getId());
		
		SortChannel channel = BeanUtil.copyProperties(sortChannelDTO, SortChannel.class);
		// 换绑设备才重新解析归属，否则沿用原值（设备没换而反查失败时不该把已有归属冲掉）
		channel.setWarehouseId(existing.getDeviceId().equals(sortChannelDTO.deviceId())
				? existing.getWarehouseId()
				: deviceWarehouseResolver.resolve(sortChannelDTO.deviceId()));
		this.updateById(channel);
	}
	
	@Override
	public List<SortChannel> listByDevice(Long deviceId) {
		LambdaQueryWrapper<SortChannel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(SortChannel::getDeviceId, deviceId)
				.orderByAsc(SortChannel::getChannelNo);
		return this.list(queryWrapper);
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		SortChannel channel = this.getById(id);
		if (channel == null) {
			throw new ServiceException("分拣通道不存在或者已被删除");
		}
		if (status == null || (status != 0 && status != 1)) {
			throw new ServiceException("通道状态只能为 0停用 或 1可用");
		}
		
		channel.setStatus(status);
		this.updateById(channel);
	}
	
	/**
	 * 校验 (device_id, channel_no) 联合唯一，更新场景排除自身
	 */
	private void checkDeviceChannelUnique(Long deviceId, Byte channelNo, Long excludeId) {
		LambdaQueryWrapper<SortChannel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(SortChannel::getDeviceId, deviceId)
				.eq(SortChannel::getChannelNo, channelNo)
				.ne(excludeId != null, SortChannel::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("该设备的 " + channelNo + " 号通道已存在");
		}
	}
}
