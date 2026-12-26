package com.jiyun.warehouse.service.warehourse;

import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.domain.dto.InventoryDTO;
import com.jiyun.warehouse.domain.dto.QueryInventoryDTO;
import com.jiyun.warehouse.domain.dto.StockAdjustDTO;
import com.jiyun.warehouse.domain.dto.StockChangeDTO;
import com.jiyun.warehouse.domain.dto.StockTransferDTO;
import com.jiyun.warehouse.domain.vo.ImportResultVO;
import com.jiyun.warehouse.domain.vo.InventoryVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface InventoryService {
	
	/**
	 * 库存建档（数量>0时记录期初入库流水并占用库位容量）
	 */
	void createInventory(InventoryDTO inventoryDTO);
	
	/**
	 * 更新库存基础资料（SKU名称/品类/安全库存/单位；换库位请走移库）
	 */
	void updateInventory(InventoryDTO inventoryDTO);
	
	/**
	 * 删除库存档案（仍有库存时拒绝）
	 */
	void removeInventory(Long id);
	
	/**
	 * 分页查询库存
	 */
	PageResult<InventoryVO> getInventoryPage(Integer number, Integer limit, QueryInventoryDTO condition);
	
	/**
	 * 安全库存告警列表（任务书 2.4-(4)：低于安全库存阈值自动列出）
	 */
	List<InventoryVO> getSafetyAlerts(Long warehouseId);
	
	/**
	 * 入库（原子加库存 + 流水 + 库位容量 + 操作人绩效）
	 */
	void stockIn(StockChangeDTO stockChangeDTO);
	
	/**
	 * 出库（原子扣减防超卖 + 流水 + 库位容量）
	 */
	void stockOut(StockChangeDTO stockChangeDTO);
	
	/**
	 * 移库（源库位扣减，目标库位增加，无档案自动建档，双向流水）
	 */
	void transfer(StockTransferDTO stockTransferDTO);
	
	/**
	 * 盘点调整（按实盘数量与账面差值调整）
	 */
	void adjust(StockAdjustDTO stockAdjustDTO);
	
	/**
	 * Excel 批量导入库存（逐行校验，返回成功/失败明细）
	 */
	ImportResultVO importExcel(MultipartFile file);
}
