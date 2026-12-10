package com.jiyun.warehouse.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.QueryWarehouseDTO;
import com.jiyun.warehouse.domain.entity.WmsWarehouse;

import java.util.List;

public interface IWmsWarehouseService extends IService<WmsWarehouse> {
	
	/**
	 * 分页查询仓库
	 */
	PageResult<WmsWarehouse> getWarehousePage(Integer number, Integer limit, QueryWarehouseDTO condition);
	
	/**
	 * 启用/停用仓库
	 */
	void changeStatus(Long id, Byte status);
	
	/**
	 * 查询所有启用中的仓库（下拉框数据源）
	 */
	List<WmsWarehouse> getEnabledList();
}
