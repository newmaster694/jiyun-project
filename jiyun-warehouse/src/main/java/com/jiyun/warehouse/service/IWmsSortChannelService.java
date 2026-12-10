package com.jiyun.warehouse.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.warehouse.domain.dto.SortChannelDTO;
import com.jiyun.warehouse.domain.entity.WmsSortChannel;

import java.util.List;

public interface IWmsSortChannelService extends IService<WmsSortChannel> {
	
	/**
	 * 新增分拣通道（校验 设备+通道号 唯一）
	 */
	void createChannel(SortChannelDTO sortChannelDTO);
	
	/**
	 * 更新分拣通道
	 */
	void updateChannel(SortChannelDTO sortChannelDTO);
	
	/**
	 * 查询指定设备的全部分拣通道
	 */
	List<WmsSortChannel> listByDevice(Long deviceId);
	
	/**
	 * 启用/停用通道
	 */
	void changeStatus(Long id, Byte status);
}
