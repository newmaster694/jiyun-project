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
 * 订单表（order 为 MySQL 保留字，表名需反引号转义）
 */
@Data
@TableName(value = "`order`")
public class Order {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 订单号
	 */
	private String orderNo;
	
	/**
	 * 客户id
	 */
	private Long customerId;
	
	/**
	 * 发货仓库
	 */
	private Long warehouseId;
	
	/**
	 * 收货人
	 */
	private String receiverName;
	
	/**
	 * 收货电话
	 */
	private String receiverPhone;
	
	/**
	 * 收货地址
	 */
	private String receiverAddress;
	
	/**
	 * 收货地经度
	 */
	private BigDecimal receiverLng;
	
	/**
	 * 收货地纬度
	 */
	private BigDecimal receiverLat;
	
	/**
	 * 申报总重量(kg)
	 */
	private BigDecimal declaredWeight;
	
	/**
	 * 订单金额
	 */
	private BigDecimal totalAmount;
	
	/**
	 * 状态机 0待审核 1已审核 2已入库 3分拣中 4已出库 5运输中 6已签收 7已取消
	 */
	private Byte status;
	
	/**
	 * 审核人
	 */
	private Long auditUserId;
	
	/**
	 * 审核时间
	 */
	private LocalDateTime auditTime;
	
	/**
	 * 签收时间
	 */
	private LocalDateTime signTime;
	
	private String remark;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
