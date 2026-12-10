package com.jiyun.warehouse.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.LocationDTO;
import com.jiyun.warehouse.domain.dto.QueryLocationDTO;
import com.jiyun.warehouse.domain.entity.WmsLocation;

public interface IWmsLocationService extends IService<WmsLocation> {
	
	/**
	 * 新增库位（校验所属仓库存在、仓库内编码唯一）
	 */
	void createLocation(LocationDTO locationDTO);
	
	/**
	 * 更新库位
	 */
	void updateLocation(LocationDTO locationDTO);
	
	/**
	 * 删除库位（库位上仍有库存时拒绝删除）
	 */
	void removeLocation(Long id);
	
	/**
	 * 分页查询库位
	 */
	PageResult<WmsLocation> getLocationPage(Integer number, Integer limit, QueryLocationDTO condition);
	
	/**
	 * 变更库位状态（0空闲 1占用 2锁定 3禁用）
	 */
	void changeStatus(Long id, Byte status);
}
