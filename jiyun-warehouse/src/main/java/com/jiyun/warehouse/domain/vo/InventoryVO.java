package com.jiyun.warehouse.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InventoryVO {
	private Long id;
	private Long warehouseId;
	private String warehouseName;
	private Long locationId;
	private String locationCode;
	private String skuCode;
	private String skuName;
	private String category;
	private Integer quantity;
	private BigDecimal totalWeight;
	private Integer safetyStock;
	private String unit;
	/**
	 * 是否低于安全库存
	 */
	private Boolean belowSafety;
	private LocalDateTime createTime;
	private LocalDateTime updateTime;
}
