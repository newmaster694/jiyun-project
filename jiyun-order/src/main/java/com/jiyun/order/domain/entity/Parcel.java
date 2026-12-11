package com.jiyun.order.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 包裹表
 */
@Data
@TableName(value = "oms_parcel")
public class Parcel {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 包裹编号
	 */
	private String parcelNo;
	
	/**
	 * 所属订单
	 */
	private Long orderId;
	
	/**
	 * RFID标签号(RC522读取)
	 */
	private String rfidTag;
	
	/**
	 * 申报重量(kg)
	 */
	private BigDecimal declaredWeight;
	
	/**
	 * 实测重量(kg, HX711)
	 */
	private BigDecimal actualWeight;
	
	/**
	 * 重量偏差百分比
	 */
	private BigDecimal weightDeviation;
	
	/**
	 * 偏差>5%标记 0正常 1异常
	 */
	private Boolean weightAbnormal;
	
	/**
	 * 货品名称
	 */
	private String goodsName;
	
	/**
	 * 品类(分拣依据)
	 */
	private String category;
	
	/**
	 * 0待入库 1已入库 2称重完成 3待分拣 4分拣中 5已分拣 6已出库 7运输中 8已签收
	 */
	private Byte status;
	
	/**
	 * 当前库位
	 */
	private Long locationId;
	
	/**
	 * 所属仓库（数据权限过滤列，跟随订单的发货仓库，不接受前端传值）
	 */
	private Long warehouseId;
	
	/**
	 * 分拣通道 1/2/3
	 */
	private Byte sortChannel;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
