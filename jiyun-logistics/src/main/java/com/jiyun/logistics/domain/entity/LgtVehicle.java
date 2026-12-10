package com.jiyun.logistics.domain.entity;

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
 * 配送车辆表
 */
@Data
@TableName(value = "lgt_vehicle")
public class LgtVehicle {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 车牌号
	 */
	@Unique(msg = "车牌号已存在")
	private String plateNo;
	
	/**
	 * 1电动车 2面包车 3货车
	 */
	private Byte vehicleType;
	
	/**
	 * 最大载重(kg)
	 */
	private BigDecimal maxLoad;
	
	/**
	 * 最大容积(m³)
	 */
	private BigDecimal maxVolume;
	
	/**
	 * 所属仓库
	 */
	private Long warehouseId;
	
	/**
	 * 1可用 0停用
	 */
	private Byte status;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
