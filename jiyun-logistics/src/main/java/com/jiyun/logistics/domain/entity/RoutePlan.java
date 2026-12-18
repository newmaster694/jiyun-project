package com.jiyun.logistics.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import com.jiyun.logistics.domain.enums.RoutePlanStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 路径规划方案表(VRP/TSP计算结果)
 */
@Data
public class RoutePlan {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 计划编号
	 */
	private String planNo;
	
	/**
	 * 出发点仓库
	 */
	private Long warehouseId;
	
	/**
	 * 指派骑手
	 */
	private Long riderId;
	
	/**
	 * 指派车辆
	 */
	private Long vehicleId;
	
	/**
	 * 算法 GREEDY/NN/GA/ACO/MAP_API
	 */
	private RouteAlgorithm algorithm;
	
	/**
	 * 触发来源 1硬件按键(MQTT order/new) 2后台手动
	 */
	private Byte triggerSource;
	
	/**
	 * 触发按键设备
	 */
	private Long deviceId;
	
	/**
	 * 总里程(km)
	 */
	private BigDecimal totalDistance;
	
	/**
	 * 预计总时长(分钟)
	 */
	private Integer totalDuration;
	
	/**
	 * 载货总重(kg)
	 */
	private BigDecimal totalWeight;
	
	/**
	 * 0已生成 1配送中 2已完成 3已取消
	 */
	private RoutePlanStatus status;
	
	private LocalDateTime startedAt;
	
	private LocalDateTime finishedAt;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
