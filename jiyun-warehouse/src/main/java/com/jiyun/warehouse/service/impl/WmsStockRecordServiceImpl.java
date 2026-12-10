package com.jiyun.warehouse.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsStockRecordMapper;
import com.jiyun.warehouse.domain.dto.QueryStockRecordDTO;
import com.jiyun.warehouse.domain.entity.WmsStockRecord;
import com.jiyun.warehouse.service.IWmsStockRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class WmsStockRecordServiceImpl implements IWmsStockRecordService {
	
	private final WmsStockRecordMapper wmsStockRecordMapper;
	
	@Override
	public PageResult<WmsStockRecord> getRecordPage(Integer number, Integer limit, QueryStockRecordDTO condition) {
		LambdaQueryWrapper<WmsStockRecord> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.warehouseId() != null, WmsStockRecord::getWarehouseId, condition.warehouseId())
				.eq(condition.locationId() != null, WmsStockRecord::getLocationId, condition.locationId())
				.eq(StrUtil.isNotBlank(condition.skuCode()), WmsStockRecord::getSkuCode, condition.skuCode())
				.eq(condition.parcelId() != null, WmsStockRecord::getParcelId, condition.parcelId())
				.eq(condition.type() != null, WmsStockRecord::getType, condition.type())
				.ge(condition.beginTime() != null, WmsStockRecord::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, WmsStockRecord::getCreateTime, condition.endTime())
				.orderByDesc(WmsStockRecord::getId);
		
		Page<WmsStockRecord> page = wmsStockRecordMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
