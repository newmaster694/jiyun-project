package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsInventoryMapper;
import com.jiyun.warehouse.dao.WmsLocationMapper;
import com.jiyun.warehouse.dao.WmsWarehouseMapper;
import com.jiyun.warehouse.domain.dto.LocationDTO;
import com.jiyun.warehouse.domain.dto.QueryLocationDTO;
import com.jiyun.warehouse.domain.entity.WmsInventory;
import com.jiyun.warehouse.domain.entity.WmsLocation;
import com.jiyun.warehouse.domain.enums.LocationStatus;
import com.jiyun.warehouse.service.IWmsLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@RequiredArgsConstructor
@Service
public class WmsLocationServiceImpl extends ServiceImpl<WmsLocationMapper, WmsLocation> implements IWmsLocationService {
	
	private final WmsWarehouseMapper wmsWarehouseMapper;
	private final WmsInventoryMapper wmsInventoryMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void createLocation(LocationDTO locationDTO) {
		checkWarehouse(locationDTO.warehouseId());
		checkLocationCodeUnique(locationDTO.warehouseId(), locationDTO.locationCode(), null);
		
		WmsLocation location = BeanUtil.copyProperties(locationDTO, WmsLocation.class);
		location.setUsed(BigDecimal.ZERO);
		location.setStatus(locationDTO.status() == null ? LocationStatus.FREE.getCode() : locationDTO.status());
		location.setDeleted(false);
		
		this.save(location);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateLocation(LocationDTO locationDTO) {
		WmsLocation existing = getExisting(locationDTO.id());
		checkWarehouse(locationDTO.warehouseId());
		checkLocationCodeUnique(locationDTO.warehouseId(), locationDTO.locationCode(), existing.getId());
		
		WmsLocation location = BeanUtil.copyProperties(locationDTO, WmsLocation.class);
		//已用容量由库存变动维护，不接受前端直接修改
		location.setUsed(null);
		
		this.updateById(location);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeLocation(Long id) {
		getExisting(id);
		
		//库位上仍有库存时不允许删除，防止库存记录指向不存在的库位
		LambdaQueryWrapper<WmsInventory> inventoryWrapper = new LambdaQueryWrapper<>();
		inventoryWrapper.eq(WmsInventory::getLocationId, id)
				.gt(WmsInventory::getQuantity, 0);
		if (wmsInventoryMapper.exists(inventoryWrapper)) {
			throw new ServiceException("该库位上仍有库存，请先移库后再删除");
		}
		
		this.removeById(id);
	}
	
	@Override
	public PageResult<WmsLocation> getLocationPage(Integer number, Integer limit, QueryLocationDTO condition) {
		LambdaQueryWrapper<WmsLocation> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.warehouseId() != null, WmsLocation::getWarehouseId, condition.warehouseId())
				.like(StrUtil.isNotBlank(condition.locationCode()), WmsLocation::getLocationCode, condition.locationCode())
				.eq(StrUtil.isNotBlank(condition.area()), WmsLocation::getArea, condition.area())
				.eq(condition.status() != null, WmsLocation::getStatus, condition.status())
				.orderByAsc(WmsLocation::getWarehouseId)
				.orderByAsc(WmsLocation::getLocationCode);
		
		Page<WmsLocation> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeStatus(Long id, Byte status) {
		WmsLocation location = getExisting(id);
		//通过枚举校验状态合法性
		LocationStatus.of(status);
		
		location.setStatus(status);
		this.updateById(location);
	}
	
	private WmsLocation getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("库位id不能为空");
		}
		WmsLocation location = this.getById(id);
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
		LambdaQueryWrapper<WmsLocation> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsLocation::getWarehouseId, warehouseId)
				.eq(WmsLocation::getLocationCode, locationCode)
				.ne(excludeId != null, WmsLocation::getId, excludeId);
		
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("该仓库下库位编码已存在：" + locationCode);
		}
	}
}
