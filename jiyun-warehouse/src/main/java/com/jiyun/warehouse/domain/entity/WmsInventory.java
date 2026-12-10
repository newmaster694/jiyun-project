package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存表
 */
@Data
@TableName(value = "wms_inventory")
public class WmsInventory {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	private Long warehouseId;
	
	/**
	 * 库位
	 */
	private Long locationId;
	
	/**
	 * SKU编码
	 */
	private String skuCode;
	
	/**
	 * SKU名称
	 */
	private String skuName;
	
	/**
	 * 品类
	 */
	private String category;
	
	/**
	 * 库存数量
	 */
	private Integer quantity;
	
	/**
	 * 库存总重(kg)
	 */
	private BigDecimal totalWeight;
	
	/**
	 * 安全库存
	 */
	private Integer safetyStock;
	
	/**
	 * 单位
	 */
	private String unit;
	
	/**
	 * 乐观锁版本号
	 */
	@Version
	private Integer version;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
