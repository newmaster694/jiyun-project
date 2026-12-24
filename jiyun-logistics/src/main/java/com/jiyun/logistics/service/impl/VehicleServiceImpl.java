package com.jiyun.logistics.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.dao.LgtVehicleMapper;
import com.jiyun.logistics.domain.dto.QueryVehicleDTO;
import com.jiyun.logistics.domain.dto.VehicleDTO;
import com.jiyun.logistics.domain.entity.Vehicle;
import com.jiyun.logistics.service.IVehicleService;
import org.springframework.stereotype.Service;

@Service
public class VehicleServiceImpl extends ServiceImpl<LgtVehicleMapper, Vehicle> implements IVehicleService {
	
	@Override
	public void createVehicle(VehicleDTO vehicleDTO) {
		checkPlateNoUnique(vehicleDTO.plateNo(), null);
		
		Vehicle vehicle = BeanUtil.copyProperties(vehicleDTO, Vehicle.class);
		vehicle.setVehicleType(vehicleDTO.vehicleType() == null ? (byte) 1 : vehicleDTO.vehicleType());
		vehicle.setStatus(vehicleDTO.status() == null ? (byte) 1 : vehicleDTO.status());
		vehicle.setDeleted(false);
		
		this.save(vehicle);
	}
	
	@Override
	public void updateVehicle(VehicleDTO vehicleDTO) {
		checkPlateNoUnique(vehicleDTO.plateNo(), vehicleDTO.id());
		
		Vehicle vehicle = BeanUtil.copyProperties(vehicleDTO, Vehicle.class);
		this.updateById(vehicle);
	}
	
	@Override
	public PageResult<Vehicle> getVehiclePage(Integer number, Integer limit, QueryVehicleDTO condition) {
		LambdaQueryWrapper<Vehicle> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.plateNo()), Vehicle::getPlateNo, condition.plateNo())
				.eq(condition.vehicleType() != null, Vehicle::getVehicleType, condition.vehicleType())
				.eq(condition.warehouseId() != null, Vehicle::getWarehouseId, condition.warehouseId())
				.eq(condition.status() != null, Vehicle::getStatus, condition.status())
				.orderByDesc(Vehicle::getId);
		
		Page<Vehicle> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		Vehicle vehicle = this.getById(id);
		if (vehicle == null) {
			throw new ServiceException("车辆不存在或者已被删除");
		}
		if (status == null || (status != 0 && status != 1)) {
			throw new ServiceException("车辆状态只能为 0停用 或 1可用");
		}
		
		vehicle.setStatus(status);
		this.updateById(vehicle);
	}
	
	/**
	 * 校验车牌号唯一，更新场景排除自身
	 */
	private void checkPlateNoUnique(String plateNo, Long excludeId) {
		LambdaQueryWrapper<Vehicle> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Vehicle::getPlateNo, plateNo)
				.ne(excludeId != null, Vehicle::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("车牌号已存在");
		}
	}
}
