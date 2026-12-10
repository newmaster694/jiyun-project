package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.warehouse.dao.WmsSortChannelMapper;
import com.jiyun.warehouse.domain.dto.SortChannelDTO;
import com.jiyun.warehouse.domain.entity.WmsSortChannel;
import com.jiyun.warehouse.service.IWmsSortChannelService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsSortChannelServiceImpl extends ServiceImpl<WmsSortChannelMapper, WmsSortChannel> implements IWmsSortChannelService {
	
	@Override
	public void createChannel(SortChannelDTO sortChannelDTO) {
		checkDeviceChannelUnique(sortChannelDTO.deviceId(), sortChannelDTO.channelNo(), null);
		
		WmsSortChannel channel = BeanUtil.copyProperties(sortChannelDTO, WmsSortChannel.class);
		channel.setStatus(sortChannelDTO.status() == null ? (byte) 1 : sortChannelDTO.status());
		channel.setDeleted(false);
		
		this.save(channel);
	}
	
	@Override
	public void updateChannel(SortChannelDTO sortChannelDTO) {
		WmsSortChannel existing = this.getById(sortChannelDTO.id());
		if (existing == null) {
			throw new ServiceException("分拣通道不存在或者已被删除");
		}
		checkDeviceChannelUnique(sortChannelDTO.deviceId(), sortChannelDTO.channelNo(), existing.getId());
		
		WmsSortChannel channel = BeanUtil.copyProperties(sortChannelDTO, WmsSortChannel.class);
		this.updateById(channel);
	}
	
	@Override
	public List<WmsSortChannel> listByDevice(Long deviceId) {
		LambdaQueryWrapper<WmsSortChannel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsSortChannel::getDeviceId, deviceId)
				.orderByAsc(WmsSortChannel::getChannelNo);
		return this.list(queryWrapper);
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		WmsSortChannel channel = this.getById(id);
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
		LambdaQueryWrapper<WmsSortChannel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsSortChannel::getDeviceId, deviceId)
				.eq(WmsSortChannel::getChannelNo, channelNo)
				.ne(excludeId != null, WmsSortChannel::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("该设备的 " + channelNo + " 号通道已存在");
		}
	}
}
