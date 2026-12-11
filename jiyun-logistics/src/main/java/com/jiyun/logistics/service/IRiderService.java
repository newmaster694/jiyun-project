package com.jiyun.logistics.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.domain.dto.QueryRiderDTO;
import com.jiyun.logistics.domain.dto.RiderLocationDTO;
import com.jiyun.logistics.domain.entity.Rider;

public interface IRiderService extends IService<Rider> {
	
	PageResult<Rider> getRiderPage(Integer number, Integer limit, QueryRiderDTO condition);
	
	/**
	 * 更新骑手当前位置（模拟定位上报，地图实时展示数据源）
	 */
	void updateLocation(RiderLocationDTO riderLocationDTO);
	
	/**
	 * 变更工作状态（0空闲 1配送中 2休息）
	 */
	void changeWorkStatus(Long id, Byte workStatus);
}
