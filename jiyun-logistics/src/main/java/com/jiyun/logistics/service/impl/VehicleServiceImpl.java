package com.jiyun.logistics.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.dao.LgtVehicleMapper;
import com.jiyun.logistics.domain.dto.QueryVehicleDTO;
import com.jiyun.logistics.domain.entity.LgtVehicle;
import com.jiyun.logistics.service.IVehicleService;
import org.springframework.stereotype.Service;

@Service
public class VehicleServiceImpl extends ServiceImpl<LgtVehicleMapper, LgtVehicle> implements IVehicleService {
	
	@Override
	public PageResult<LgtVehicle> getVehiclePage(Integer number, Integer limit, QueryVehicleDTO condition) {
		LambdaQueryWrapper<LgtVehicle> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.plateNo()), LgtVehicle::getPlateNo, condition.plateNo())
				.eq(condition.vehicleType() != null, LgtVehicle::getVehicleType, condition.vehicleType())
				.eq(condition.warehouseId() != null, LgtVehicle::getWarehouseId, condition.warehouseId())
				.eq(condition.status() != null, LgtVehicle::getStatus, condition.status())
				.orderByDesc(LgtVehicle::getId);
		
		Page<LgtVehicle> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		LgtVehicle vehicle = this.getById(id);
		if (vehicle == null) {
			throw new ServiceException("车辆不存在或者已被删除");
		}
		if (status == null || (status != 0 && status != 1)) {
			throw new ServiceException("车辆状态只能为 0停用 或 1可用");
		}
		
		vehicle.setStatus(status);
		this.updateById(vehicle);
	}
}
