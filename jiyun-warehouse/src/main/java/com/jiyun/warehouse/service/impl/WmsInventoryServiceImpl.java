package com.jiyun.warehouse.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsInventoryMapper;
import com.jiyun.warehouse.dao.WmsLocationMapper;
import com.jiyun.warehouse.dao.WmsStockRecordMapper;
import com.jiyun.warehouse.dao.WmsWarehouseMapper;
import com.jiyun.warehouse.domain.dto.InventoryDTO;
import com.jiyun.warehouse.domain.dto.InventoryImportDTO;
import com.jiyun.warehouse.domain.dto.QueryInventoryDTO;
import com.jiyun.warehouse.domain.dto.StockAdjustDTO;
import com.jiyun.warehouse.domain.dto.StockChangeDTO;
import com.jiyun.warehouse.domain.dto.StockTransferDTO;
import com.jiyun.warehouse.domain.entity.WmsInventory;
import com.jiyun.warehouse.domain.entity.WmsLocation;
import com.jiyun.warehouse.domain.entity.WmsStockRecord;
import com.jiyun.warehouse.domain.entity.WmsWarehouse;
import com.jiyun.warehouse.domain.enums.LocationStatus;
import com.jiyun.warehouse.domain.enums.StockRecordType;
import com.jiyun.warehouse.domain.vo.ImportResultVO;
import com.jiyun.warehouse.domain.vo.InventoryVO;
import com.jiyun.warehouse.service.IWmsInventoryService;
import com.jiyun.warehouse.service.IWmsPerformanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class WmsInventoryServiceImpl implements IWmsInventoryService {
	
	private final WmsInventoryMapper wmsInventoryMapper;
	private final WmsStockRecordMapper wmsStockRecordMapper;
	private final WmsLocationMapper wmsLocationMapper;
	private final WmsWarehouseMapper wmsWarehouseMapper;
	private final IWmsPerformanceService wmsPerformanceService;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void createInventory(InventoryDTO inventoryDTO) {
		WmsLocation location = getUsableLocation(inventoryDTO.locationId());
		checkSkuUniqueOnLocation(inventoryDTO.locationId(), inventoryDTO.skuCode(), null);
		
		WmsInventory inventory = BeanUtil.copyProperties(inventoryDTO, WmsInventory.class);
		//所属仓库以库位为准，保证数据一致
		inventory.setWarehouseId(location.getWarehouseId());
		inventory.setQuantity(inventoryDTO.quantity() == null ? 0 : inventoryDTO.quantity());
		inventory.setSafetyStock(inventoryDTO.safetyStock() == null ? 0 : inventoryDTO.safetyStock());
		inventory.setUnit(StrUtil.blankToDefault(inventoryDTO.unit(), "件"));
		inventory.setTotalWeight(inventoryDTO.totalWeight() == null ? BigDecimal.ZERO : inventoryDTO.totalWeight());
		inventory.setVersion(0);
		inventory.setDeleted(false);
		
		wmsInventoryMapper.insert(inventory);
		
		//建档即有库存：记期初入库流水并占用库位容量
		if (inventory.getQuantity() > 0) {
			writeRecord(inventory, StockRecordType.INBOUND, inventory.getQuantity(),
					0, inventory.getQuantity(), null, null, "建档期初库存");
			updateLocationUsage(location, inventory.getTotalWeight());
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateInventory(InventoryDTO inventoryDTO) {
		WmsInventory inventory = getExisting(inventoryDTO.id());
		
		//只允许修改基础资料；数量变动必须走入库/出库/盘点以保留流水，换库位必须走移库
		inventory.setSkuName(inventoryDTO.skuName());
		inventory.setCategory(inventoryDTO.category());
		if (inventoryDTO.safetyStock() != null) {
			inventory.setSafetyStock(inventoryDTO.safetyStock());
		}
		if (StrUtil.isNotBlank(inventoryDTO.unit())) {
			inventory.setUnit(inventoryDTO.unit());
		}
		
		wmsInventoryMapper.updateById(inventory);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void removeInventory(Long id) {
		WmsInventory inventory = getExisting(id);
		if (inventory.getQuantity() > 0) {
			throw new ServiceException("该档案仍有库存 " + inventory.getQuantity() + inventory.getUnit() + "，请先出库清零");
		}
		wmsInventoryMapper.deleteById(id);
	}
	
	@Override
	public PageResult<InventoryVO> getInventoryPage(Integer number, Integer limit, QueryInventoryDTO condition) {
		LambdaQueryWrapper<WmsInventory> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.warehouseId() != null, WmsInventory::getWarehouseId, condition.warehouseId())
				.eq(condition.locationId() != null, WmsInventory::getLocationId, condition.locationId())
				.like(StrUtil.isNotBlank(condition.skuCode()), WmsInventory::getSkuCode, condition.skuCode())
				.like(StrUtil.isNotBlank(condition.skuName()), WmsInventory::getSkuName, condition.skuName())
				.eq(StrUtil.isNotBlank(condition.category()), WmsInventory::getCategory, condition.category())
				//低于安全库存过滤（任务书 2.4-(4)）
				.apply(Boolean.TRUE.equals(condition.belowSafety()), "quantity < safety_stock")
				.orderByDesc(WmsInventory::getId);
		
		Page<WmsInventory> page = wmsInventoryMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public List<InventoryVO> getSafetyAlerts(Long warehouseId) {
		LambdaQueryWrapper<WmsInventory> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(warehouseId != null, WmsInventory::getWarehouseId, warehouseId)
				.gt(WmsInventory::getSafetyStock, 0)
				.apply("quantity < safety_stock")
				.orderByAsc(WmsInventory::getQuantity);
		
		return toVOList(wmsInventoryMapper.selectList(queryWrapper));
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void stockIn(StockChangeDTO stockChangeDTO) {
		WmsInventory inventory = getExisting(stockChangeDTO.inventoryId());
		int quantity = stockChangeDTO.quantity();
		BigDecimal weightDelta = unitWeight(inventory).multiply(BigDecimal.valueOf(quantity));
		
		int beforeQty = inventory.getQuantity();
		applyQuantityChange(inventory, quantity, weightDelta, "入库失败：库存档案不存在或已删除");
		
		writeRecord(inventory, StockRecordType.INBOUND, quantity, beforeQty, beforeQty + quantity,
				stockChangeDTO.parcelId(), null, StrUtil.blankToDefault(stockChangeDTO.remark(), "入库"));
		updateLocationUsage(inventory.getLocationId(), weightDelta);
		
		Long operatorId = currentUserId();
		if (operatorId != null) {
			wmsPerformanceService.incrementInbound(operatorId, 1);
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void stockOut(StockChangeDTO stockChangeDTO) {
		WmsInventory inventory = getExisting(stockChangeDTO.inventoryId());
		int quantity = stockChangeDTO.quantity();
		BigDecimal weightDelta = unitWeight(inventory).multiply(BigDecimal.valueOf(quantity));
		
		int beforeQty = inventory.getQuantity();
		//SQL 带 quantity - n >= 0 条件，影响行数为 0 即库存不足，杜绝并发超卖
		applyQuantityChange(inventory, -quantity, weightDelta.negate(), "库存不足，无法出库");
		
		writeRecord(inventory, StockRecordType.OUTBOUND, quantity, beforeQty, beforeQty - quantity,
				stockChangeDTO.parcelId(), null, StrUtil.blankToDefault(stockChangeDTO.remark(), "出库"));
		updateLocationUsage(inventory.getLocationId(), weightDelta.negate());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void transfer(StockTransferDTO stockTransferDTO) {
		WmsInventory from = getExisting(stockTransferDTO.fromInventoryId());
		WmsLocation toLocation = getUsableLocation(stockTransferDTO.toLocationId());
		
		if (toLocation.getId().equals(from.getLocationId())) {
			throw new ServiceException("目标库位与源库位相同，无需移库");
		}
		
		int quantity = stockTransferDTO.quantity();
		BigDecimal weightDelta = unitWeight(from).multiply(BigDecimal.valueOf(quantity));
		
		//目标库位容量校验
		if (toLocation.getCapacity() != null
				&& toLocation.getUsed().add(weightDelta).compareTo(toLocation.getCapacity()) > 0) {
			throw new ServiceException("目标库位容量不足，剩余 " + toLocation.getCapacity().subtract(toLocation.getUsed()) + "kg");
		}
		
		//源库存扣减（带非负守卫）
		int fromBefore = from.getQuantity();
		applyQuantityChange(from, -quantity, weightDelta.negate(), "库存不足，无法移库");
		
		//目标库位已有同SKU档案则累加，否则自动建档
		LambdaQueryWrapper<WmsInventory> targetWrapper = new LambdaQueryWrapper<>();
		targetWrapper.eq(WmsInventory::getLocationId, toLocation.getId())
				.eq(WmsInventory::getSkuCode, from.getSkuCode());
		WmsInventory to = wmsInventoryMapper.selectOne(targetWrapper);
		
		int toBefore;
		if (to == null) {
			toBefore = 0;
			to = new WmsInventory();
			to.setWarehouseId(toLocation.getWarehouseId());
			to.setLocationId(toLocation.getId());
			to.setSkuCode(from.getSkuCode());
			to.setSkuName(from.getSkuName());
			to.setCategory(from.getCategory());
			to.setQuantity(quantity);
			to.setTotalWeight(weightDelta);
			to.setSafetyStock(from.getSafetyStock());
			to.setUnit(from.getUnit());
			to.setVersion(0);
			to.setDeleted(false);
			wmsInventoryMapper.insert(to);
		} else {
			toBefore = to.getQuantity();
			applyQuantityChange(to, quantity, weightDelta, "移库失败：目标库存更新冲突，请重试");
		}
		
		WmsLocation fromLocation = wmsLocationMapper.selectById(from.getLocationId());
		String remark = StrUtil.blankToDefault(stockTransferDTO.remark(), "移库");
		
		writeRecord(from, StockRecordType.TRANSFER, quantity, fromBefore, fromBefore - quantity,
				null, null, remark + "：移出至 " + toLocation.getLocationCode());
		writeRecord(to, StockRecordType.TRANSFER, quantity, toBefore, toBefore + quantity,
				null, null, remark + "：自 " + (fromLocation == null ? from.getLocationId() : fromLocation.getLocationCode()) + " 移入");
		
		updateLocationUsage(from.getLocationId(), weightDelta.negate());
		updateLocationUsage(toLocation, weightDelta);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void adjust(StockAdjustDTO stockAdjustDTO) {
		WmsInventory inventory = getExisting(stockAdjustDTO.inventoryId());
		
		int beforeQty = inventory.getQuantity();
		int delta = stockAdjustDTO.actualQuantity() - beforeQty;
		if (delta == 0) {
			throw new ServiceException("实盘数量与账面库存一致，无需调整");
		}
		
		BigDecimal weightDelta = unitWeight(inventory).multiply(BigDecimal.valueOf(delta));
		applyQuantityChange(inventory, delta, weightDelta, "盘点调整失败：库存不足或记录已变更");
		
		writeRecord(inventory, StockRecordType.ADJUST, Math.abs(delta), beforeQty, beforeQty + delta,
				null, null, StrUtil.blankToDefault(stockAdjustDTO.remark(), delta > 0 ? "盘盈调整" : "盘亏调整"));
		updateLocationUsage(inventory.getLocationId(), weightDelta);
	}
	
	@Override
	public ImportResultVO importExcel(MultipartFile file) {
		List<InventoryImportDTO> rows;
		try {
			rows = EasyExcel.read(file.getInputStream())
					.head(InventoryImportDTO.class)
					.sheet()
					.doReadSync();
		} catch (IOException e) {
			throw new ServiceException("Excel 文件读取失败，请确认为 xlsx 格式");
		}
		
		if (rows == null || rows.isEmpty()) {
			return new ImportResultVO(0, 0, 0, List.of());
		}
		
		//库位缓存，避免逐行查库
		Map<Long, WmsLocation> locationCache = new HashMap<>();
		Set<String> fileKeys = new HashSet<>();
		List<String> errors = new ArrayList<>();
		int successCount = 0;
		
		for (int i = 0; i < rows.size(); i++) {
			//Excel 第1行是表头，数据从第2行开始
			int rowNo = i + 2;
			InventoryImportDTO row = rows.get(i);
			
			String error = validateImportRow(row, rowNo, locationCache, fileKeys);
			if (error != null) {
				errors.add(error);
				continue;
			}
			
			importRow(row, locationCache.get(row.getLocationId()));
			successCount++;
		}
		
		return new ImportResultVO(rows.size(), successCount, errors.size(), errors);
	}
	
	/**
	 * 校验导入行，返回错误信息；合法返回 null
	 */
	private String validateImportRow(InventoryImportDTO row, int rowNo,
	                                 Map<Long, WmsLocation> locationCache, Set<String> fileKeys) {
		if (row.getLocationId() == null) {
			return "第" + rowNo + "行：库位ID不能为空";
		}
		if (StrUtil.isBlank(row.getSkuCode())) {
			return "第" + rowNo + "行：SKU编码不能为空";
		}
		if (StrUtil.isBlank(row.getSkuName())) {
			return "第" + rowNo + "行：SKU名称不能为空";
		}
		if (row.getQuantity() == null || row.getQuantity() < 0) {
			return "第" + rowNo + "行：数量必须为不小于0的整数";
		}
		
		WmsLocation location = locationCache.computeIfAbsent(row.getLocationId(), wmsLocationMapper::selectById);
		if (location == null) {
			return "第" + rowNo + "行：库位不存在（ID=" + row.getLocationId() + "）";
		}
		if (location.getStatus() == LocationStatus.DISABLED.getCode()) {
			return "第" + rowNo + "行：库位 " + location.getLocationCode() + " 已禁用";
		}
		
		//文件内 (库位,SKU) 去重
		String key = row.getLocationId() + ":" + row.getSkuCode();
		if (!fileKeys.add(key)) {
			return "第" + rowNo + "行：文件内存在重复的库位+SKU（" + row.getSkuCode() + "）";
		}
		
		//数据库 (库位,SKU) 去重
		LambdaQueryWrapper<WmsInventory> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsInventory::getLocationId, row.getLocationId())
				.eq(WmsInventory::getSkuCode, row.getSkuCode());
		if (wmsInventoryMapper.exists(queryWrapper)) {
			return "第" + rowNo + "行：库位 " + location.getLocationCode() + " 已存在SKU " + row.getSkuCode() + " 的库存档案";
		}
		
		return null;
	}
	
	private void importRow(InventoryImportDTO row, WmsLocation location) {
		WmsInventory inventory = new WmsInventory();
		inventory.setWarehouseId(location.getWarehouseId());
		inventory.setLocationId(row.getLocationId());
		inventory.setSkuCode(row.getSkuCode());
		inventory.setSkuName(row.getSkuName());
		inventory.setCategory(row.getCategory());
		inventory.setQuantity(row.getQuantity());
		inventory.setSafetyStock(row.getSafetyStock() == null ? 0 : row.getSafetyStock());
		inventory.setUnit(StrUtil.blankToDefault(row.getUnit(), "件"));
		inventory.setTotalWeight(row.getTotalWeight() == null ? BigDecimal.ZERO : row.getTotalWeight());
		inventory.setVersion(0);
		inventory.setDeleted(false);
		
		wmsInventoryMapper.insert(inventory);
		
		if (inventory.getQuantity() > 0) {
			writeRecord(inventory, StockRecordType.INBOUND, inventory.getQuantity(),
					0, inventory.getQuantity(), null, null, "Excel批量导入");
			updateLocationUsage(location, inventory.getTotalWeight());
		}
	}
	
	/**
	 * 原子增减库存，影响行数为 0 时抛异常回滚事务
	 */
	private void applyQuantityChange(WmsInventory inventory, int delta, BigDecimal weightDelta, String failMessage) {
		int rows = wmsInventoryMapper.changeQuantity(inventory.getId(), delta, weightDelta);
		if (rows == 0) {
			throw new ServiceException(failMessage);
		}
	}
	
	private void writeRecord(WmsInventory inventory, StockRecordType type, int quantity,
	                         int beforeQty, int afterQty, Long parcelId, Long deviceId, String remark) {
		WmsStockRecord record = new WmsStockRecord();
		record.setWarehouseId(inventory.getWarehouseId());
		record.setLocationId(inventory.getLocationId());
		record.setSkuCode(inventory.getSkuCode());
		record.setParcelId(parcelId);
		record.setType(type.getCode());
		record.setQuantity(quantity);
		record.setBeforeQty(beforeQty);
		record.setAfterQty(afterQty);
		record.setOperatorId(currentUserId());
		record.setDeviceId(deviceId);
		record.setRemark(remark);
		
		wmsStockRecordMapper.insert(record);
	}
	
	/**
	 * 维护库位已用容量与占用状态；锁定/禁用状态不由库存变动翻转
	 */
	private void updateLocationUsage(Long locationId, BigDecimal weightDelta) {
		WmsLocation location = wmsLocationMapper.selectById(locationId);
		if (location != null) {
			updateLocationUsage(location, weightDelta);
		}
	}
	
	private void updateLocationUsage(WmsLocation location, BigDecimal weightDelta) {
		BigDecimal used = location.getUsed() == null ? BigDecimal.ZERO : location.getUsed();
		BigDecimal newUsed = used.add(weightDelta).max(BigDecimal.ZERO);
		
		location.setUsed(newUsed);
		if (location.getStatus() == LocationStatus.FREE.getCode() || location.getStatus() == LocationStatus.OCCUPIED.getCode()) {
			location.setStatus(newUsed.compareTo(BigDecimal.ZERO) > 0
					? LocationStatus.OCCUPIED.getCode()
					: LocationStatus.FREE.getCode());
		}
		
		wmsLocationMapper.updateById(location);
	}
	
	/**
	 * 单件平均重量，用于出入库时同步维护库存总重与库位容量；无历史重量时为0
	 */
	private BigDecimal unitWeight(WmsInventory inventory) {
		if (inventory.getQuantity() == null || inventory.getQuantity() <= 0
				|| inventory.getTotalWeight() == null || inventory.getTotalWeight().compareTo(BigDecimal.ZERO) <= 0) {
			return BigDecimal.ZERO;
		}
		return inventory.getTotalWeight().divide(BigDecimal.valueOf(inventory.getQuantity()), 3, RoundingMode.HALF_UP);
	}
	
	private WmsInventory getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("库存id不能为空");
		}
		WmsInventory inventory = wmsInventoryMapper.selectById(id);
		if (inventory == null) {
			throw new ServiceException("库存档案不存在或者已被删除");
		}
		return inventory;
	}
	
	private WmsLocation getUsableLocation(Long locationId) {
		if (locationId == null) {
			throw new ServiceException("库位不能为空");
		}
		WmsLocation location = wmsLocationMapper.selectById(locationId);
		if (location == null) {
			throw new ServiceException("库位不存在或者已被删除");
		}
		if (location.getStatus() == LocationStatus.DISABLED.getCode()) {
			throw new ServiceException("库位 " + location.getLocationCode() + " 已禁用，无法操作");
		}
		return location;
	}
	
	private void checkSkuUniqueOnLocation(Long locationId, String skuCode, Long excludeId) {
		LambdaQueryWrapper<WmsInventory> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsInventory::getLocationId, locationId)
				.eq(WmsInventory::getSkuCode, skuCode)
				.ne(excludeId != null, WmsInventory::getId, excludeId);
		
		if (wmsInventoryMapper.exists(queryWrapper)) {
			throw new ServiceException("该库位下已存在相同SKU的库存档案：" + skuCode);
		}
	}
	
	private Long currentUserId() {
		try {
			return StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	private List<InventoryVO> toVOList(List<WmsInventory> list) {
		if (list.isEmpty()) {
			return List.of();
		}
		
		//批量解析仓库名与库位编码，避免逐行查询
		Set<Long> warehouseIds = list.stream().map(WmsInventory::getWarehouseId).collect(Collectors.toSet());
		Set<Long> locationIds = list.stream().map(WmsInventory::getLocationId).collect(Collectors.toSet());
		
		Map<Long, String> warehouseNames = wmsWarehouseMapper.selectByIds(warehouseIds).stream()
				.collect(Collectors.toMap(WmsWarehouse::getId, WmsWarehouse::getWarehouseName));
		Map<Long, String> locationCodes = wmsLocationMapper.selectByIds(locationIds).stream()
				.collect(Collectors.toMap(WmsLocation::getId, WmsLocation::getLocationCode));
		
		return list.stream().map(inventory -> {
			InventoryVO vo = BeanUtil.copyProperties(inventory, InventoryVO.class);
			vo.setWarehouseName(warehouseNames.get(inventory.getWarehouseId()));
			vo.setLocationCode(locationCodes.get(inventory.getLocationId()));
			vo.setBelowSafety(inventory.getSafetyStock() > 0 && inventory.getQuantity() < inventory.getSafetyStock());
			return vo;
		}).toList();
	}
}
