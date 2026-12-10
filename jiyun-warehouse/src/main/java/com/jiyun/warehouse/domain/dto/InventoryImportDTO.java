package com.jiyun.warehouse.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 库存 Excel 导入行模型（任务书 2.4-(2)）
 */
@Data
public class InventoryImportDTO {
	
	@ExcelProperty("库位ID")
	private Long locationId;
	
	@ExcelProperty("SKU编码")
	private String skuCode;
	
	@ExcelProperty("SKU名称")
	private String skuName;
	
	@ExcelProperty("品类")
	private String category;
	
	@ExcelProperty("数量")
	private Integer quantity;
	
	@ExcelProperty("安全库存")
	private Integer safetyStock;
	
	@ExcelProperty("单位")
	private String unit;
	
	@ExcelProperty("总重量(kg)")
	private BigDecimal totalWeight;
}
