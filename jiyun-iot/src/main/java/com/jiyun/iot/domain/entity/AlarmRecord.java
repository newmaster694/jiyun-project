package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.iot.domain.enums.AlarmLevel;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.domain.enums.AlarmStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警记录表
 */
@Data
@TableName(value = "alarm_record")
public class AlarmRecord {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 命中规则
	 */
	private Long ruleId;
	
	/**
	 * 级别(冗余)
	 */
	private AlarmLevel alarmLevel;
	
	/**
	 * 告警源(冗余)
	 */
	private AlarmSourceType sourceType;
	
	/**
	 * 相关设备
	 */
	private Long deviceId;
	
	/**
	 * 相关仓库
	 */
	private Long warehouseId;
	
	/**
	 * 相关业务ID(包裹/库存等)
	 */
	private Long bizId;
	
	/**
	 * 告警内容 如 温度42.5℃超过阈值40℃
	 */
	private String alarmContent;
	
	/**
	 * 触发时指标值
	 */
	private BigDecimal metricValue;
	
	/**
	 * 0未处理 1处理中 2已处理 3已忽略
	 */
	private AlarmStatus status;
	
	/**
	 * 处理人
	 */
	private Long handledUserId;
	
	/**
	 * 处理时间
	 */
	private LocalDateTime handledAt;
	
	/**
	 * 处理备注
	 */
	private String handleRemark;
	
	/**
	 * 升级生成的工单(模块8)
	 */
	private Long workOrderId;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
