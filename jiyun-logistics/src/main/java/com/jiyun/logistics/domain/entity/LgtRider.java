package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 骑手/配送员表
 */
@Data
@TableName(value = "lgt_rider")
public class LgtRider {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 关联系统用户(可空)
	 */
	private Long userId;
	
	/**
	 * 骑手/司机姓名
	 */
	private String riderName;
	
	private String phone;
	
	/**
	 * 绑定车辆
	 */
	private Long vehicleId;
	
	/**
	 * 所属仓库
	 */
	private Long warehouseId;
	
	/**
	 * 当前经度(模拟)
	 */
	private BigDecimal curLng;
	
	/**
	 * 当前纬度(模拟)
	 */
	private BigDecimal curLat;
	
	/**
	 * 0空闲 1配送中 2休息
	 */
	private Byte workStatus;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
