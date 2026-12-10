package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库位表
 */
@Data
@TableName(value = "wms_location")
public class WmsLocation {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 所属仓库
	 */
	private Long warehouseId;
	
	/**
	 * 库位编码 如 A-01-03 (A区-01架-03层)
	 */
	private String locationCode;
	
	/**
	 * 区 A/B/C
	 */
	private String area;
	
	/**
	 * 架号
	 */
	private String rack;
	
	/**
	 * 层号
	 */
	private String layer;
	
	/**
	 * 容量(kg)
	 */
	private BigDecimal capacity;
	
	/**
	 * 已用(kg)
	 */
	private BigDecimal used;
	
	/**
	 * 0空闲 1占用 2锁定 3禁用
	 */
	private Byte status;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
