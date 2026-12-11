package com.jiyun.warehouse.service;

import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.QueryStockRecordDTO;
import com.jiyun.warehouse.domain.entity.StockRecord;

public interface IWmsStockRecordService {
	
	/**
	 * 分页查询出入库流水（任务书 2.4-(3)：库存流水，支持库位查询、条件筛选）
	 */
	PageResult<StockRecord> getRecordPage(Integer number, Integer limit, QueryStockRecordDTO condition);
}
