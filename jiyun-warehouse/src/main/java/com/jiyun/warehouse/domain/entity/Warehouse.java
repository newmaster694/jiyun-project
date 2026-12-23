package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 仓库表
 */
@Data
public class Warehouse {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 仓库编码
	 */
	private String warehouseCode;
	
	/**
	 * 仓库名称
	 */
	private String warehouseName;
	
	/**
	 * 仓库地址
	 */
	private String address;
	
	/**
	 * 经度(路径规划用)
	 */
	private BigDecimal longitude;
	
	/**
	 * 纬度
	 */
	private BigDecimal latitude;
	
	/**
	 * 1启用 0停用
	 */
	private Byte status;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
