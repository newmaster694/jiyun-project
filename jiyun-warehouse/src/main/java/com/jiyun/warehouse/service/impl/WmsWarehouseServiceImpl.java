package com.jiyun.warehouse.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsWarehouseMapper;
import com.jiyun.warehouse.domain.dto.QueryWarehouseDTO;
import com.jiyun.warehouse.domain.entity.WmsWarehouse;
import com.jiyun.warehouse.service.IWmsWarehouseService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsWarehouseServiceImpl extends ServiceImpl<WmsWarehouseMapper, WmsWarehouse> implements IWmsWarehouseService {
	
	@Override
	public PageResult<WmsWarehouse> getWarehousePage(Integer number, Integer limit, QueryWarehouseDTO condition) {
		LambdaQueryWrapper<WmsWarehouse> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.warehouseCode()), WmsWarehouse::getWarehouseCode, condition.warehouseCode())
				.like(StrUtil.isNotBlank(condition.warehouseName()), WmsWarehouse::getWarehouseName, condition.warehouseName())
				.eq(condition.status() != null, WmsWarehouse::getStatus, condition.status())
				.orderByDesc(WmsWarehouse::getId);
		
		Page<WmsWarehouse> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		WmsWarehouse warehouse = this.getById(id);
		if (warehouse == null) {
			throw new ServiceException("仓库不存在或者已被删除");
		}
		if (status == null || (status != 0 && status != 1)) {
			throw new ServiceException("仓库状态只能为 0停用 或 1启用");
		}
		
		warehouse.setStatus(status);
		this.updateById(warehouse);
	}
	
	@Override
	public List<WmsWarehouse> getEnabledList() {
		LambdaQueryWrapper<WmsWarehouse> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsWarehouse::getStatus, (byte) 1);
		return this.list(queryWrapper);
	}
}
