package com.jiyun.warehouse.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsStockRecordMapper;
import com.jiyun.warehouse.domain.dto.QueryStockRecordDTO;
import com.jiyun.warehouse.domain.entity.StockRecord;
import com.jiyun.warehouse.service.IWmsStockRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class WmsStockRecordServiceImpl implements IWmsStockRecordService {
	
	private final WmsStockRecordMapper wmsStockRecordMapper;
	
	@Override
	public PageResult<StockRecord> getRecordPage(Integer number, Integer limit, QueryStockRecordDTO condition) {
		LambdaQueryWrapper<StockRecord> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.warehouseId() != null, StockRecord::getWarehouseId, condition.warehouseId())
				.eq(condition.locationId() != null, StockRecord::getLocationId, condition.locationId())
				.eq(StrUtil.isNotBlank(condition.skuCode()), StockRecord::getSkuCode, condition.skuCode())
				.eq(condition.parcelId() != null, StockRecord::getParcelId, condition.parcelId())
				.eq(condition.type() != null, StockRecord::getType, condition.type())
				.ge(condition.beginTime() != null, StockRecord::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, StockRecord::getCreateTime, condition.endTime())
				.orderByDesc(StockRecord::getId);
		
		Page<StockRecord> page = wmsStockRecordMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
