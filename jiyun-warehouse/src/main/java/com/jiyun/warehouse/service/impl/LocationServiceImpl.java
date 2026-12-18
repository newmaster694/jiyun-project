package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.InventoryMapper;
import com.jiyun.warehouse.dao.LocationMapper;
import com.jiyun.warehouse.dao.WarehouseMapper;
import com.jiyun.warehouse.domain.dto.LocationDTO;
import com.jiyun.warehouse.domain.dto.QueryLocationDTO;
import com.jiyun.warehouse.domain.entity.Inventory;
import com.jiyun.warehouse.domain.entity.Location;
import com.jiyun.warehouse.domain.enums.LocationStatus;
import com.jiyun.warehouse.service.ILocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@RequiredArgsConstructor
@Service
public class LocationServiceImpl extends ServiceImpl<LocationMapper, Location> implements ILocationService {
	
	private final WarehouseMapper wmsWarehouseMapper;
	private final InventoryMapper wmsInventoryMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void createLocation(LocationDTO locationDTO) {
		checkWarehouse(locationDTO.warehouseId());
		checkLocationCodeUnique(locationDTO.warehouseId(), locationDTO.locationCode(), null);
		
		Location location = BeanUtil.copyProperties(locationDTO, Location.class);
		location.setUsed(BigDecimal.ZERO);
		location.setStatus(locationDTO.status() == null ? LocationStatus.FREE : LocationStatus.of(locationDTO.status()));
		location.setDeleted(false);
		
		this.save(location);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateLocation(LocationDTO locationDTO) {
		Location existing = getExisting(locationDTO.id());
		checkWarehouse(locationDTO.warehouseId());
		checkLocationCodeUnique(locationDTO.warehouseId(), locationDTO.locationCode(), existing.getId());
		
		Location location = BeanUtil.copyProperties(locationDTO, Location.class);
		//已用容量由库存变动维护，不接受前端直接修改
		location.setUsed(null);
		location.setStatus(locationDTO.status() == null ? null : LocationStatus.of(locationDTO.status()));
		
		this.updateById(location);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeLocation(Long id) {
		getExisting(id);
		
		//库位上仍有库存时不允许删除，防止库存记录指向不存在的库位
		LambdaQueryWrapper<Inventory> inventoryWrapper = new LambdaQueryWrapper<>();
		inventoryWrapper.eq(Inventory::getLocationId, id)
				.gt(Inventory::getQuantity, 0);
		if (wmsInventoryMapper.exists(inventoryWrapper)) {
			throw new ServiceException("该库位上仍有库存，请先移库后再删除");
		}
		
		this.removeById(id);
	}
	
	@Override
	public PageResult<Location> getLocationPage(Integer number, Integer limit, QueryLocationDTO condition) {
		LambdaQueryWrapper<Location> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.warehouseId() != null, Location::getWarehouseId, condition.warehouseId())
				.like(StrUtil.isNotBlank(condition.locationCode()), Location::getLocationCode, condition.locationCode())
				.eq(StrUtil.isNotBlank(condition.area()), Location::getArea, condition.area())
				.eq(condition.status() != null, Location::getStatus, condition.status())
				.orderByAsc(Location::getWarehouseId)
				.orderByAsc(Location::getLocationCode);
		
		Page<Location> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		Location location = getExisting(id);
		location.setStatus(LocationStatus.of(status));
		this.updateById(location);
	}
	
	private Location getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("库位id不能为空");
		}
		Location location = this.getById(id);
		if (location == null) {
			throw new ServiceException("库位不存在或者已被删除");
		}
		return location;
	}
	
	private void checkWarehouse(Long warehouseId) {
		if (wmsWarehouseMapper.selectById(warehouseId) == null) {
			throw new ServiceException("所属仓库不存在或者已被删除");
		}
	}
	
	/**
	 * 校验 (warehouse_id, location_code) 联合唯一，更新场景排除自身
	 */
	private void checkLocationCodeUnique(Long warehouseId, String locationCode, Long excludeId) {
		LambdaQueryWrapper<Location> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Location::getWarehouseId, warehouseId)
				.eq(Location::getLocationCode, locationCode)
				.ne(excludeId != null, Location::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("该仓库下库位编码已存在：" + locationCode);
		}
	}
}
