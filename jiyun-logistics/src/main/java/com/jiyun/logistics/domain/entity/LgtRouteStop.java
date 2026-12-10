package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 配送路线途经点表
 */
@Data
@TableName(value = "lgt_route_stop")
public class LgtRouteStop {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 所属方案
	 */
	private Long planId;
	
	/**
	 * 配送顺序
	 */
	private Integer seq;
	
	/**
	 * 目标订单
	 */
	private Long orderId;
	
	/**
	 * 配送地址
	 */
	private String address;
	
	private BigDecimal longitude;
	
	private BigDecimal latitude;
	
	/**
	 * 距上一点里程(km)
	 */
	private BigDecimal distance;
	
	/**
	 * 预计到达时间
	 */
	private LocalDateTime eta;
	
	/**
	 * 实际到达时间
	 */
	private LocalDateTime actualArriveAt;
	
	/**
	 * 0待配送 1已到达 2已签收 3异常
	 */
	private Byte status;
}
