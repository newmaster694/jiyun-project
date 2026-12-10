package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.common.annotation.Unique;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 仓库表
 */
@Data
@TableName(value = "wms_warehouse")
public class WmsWarehouse {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 仓库编码
	 */
	@Unique(msg = "仓库编码已存在")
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
	 * 负责人(仓管员)
	 */
	private Long managerId;
	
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
