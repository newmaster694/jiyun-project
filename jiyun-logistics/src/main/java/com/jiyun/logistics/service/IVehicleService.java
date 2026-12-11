package com.jiyun.logistics.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.domain.dto.QueryVehicleDTO;
import com.jiyun.logistics.domain.entity.Vehicle;

public interface IVehicleService extends IService<Vehicle> {
	
	PageResult<Vehicle> getVehiclePage(Integer number, Integer limit, QueryVehicleDTO condition);
	
	/**
	 * 启用/停用车辆
	 */
	void changeStatus(Long id, Byte status);
}
