package com.jiyun.iot.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jiyun.iot.domain.enums.AlarmLevel;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 告警规则表(可配置阈值)
 */
@Data
@TableName(value = "alarm_rule")
public class AlarmRule {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 规则名称
	 */
	private String ruleName;
	
	/**
	 * 告警源 1环境 2称重 3分拣 4库存 5设备离线 6绩效
	 */
	private AlarmSourceType sourceType;
	
	/**
	 * 监测指标 temperature/smoke/weight_deviation/stock_qty...
	 */
	private String metric;
	
	/**
	 * 比较符 > >= < <= =
	 */
	private String compareOp;
	
	/**
	 * 阈值
	 */
	private BigDecimal threshold;
	
	/**
	 * 持续N秒才触发,0为立即
	 */
	private Integer durationSec;
	
	/**
	 * 级别 1紧急 2重要 3提示
	 */
	private AlarmLevel alarmLevel;
	
	/**
	 * 通知渠道,逗号分隔 SITE/EMAIL/SMS/BUZZER
	 */
	private String notifyChannels;
	
	/**
	 * 限定设备(空=全部)
	 */
	private Long deviceId;
	
	private Boolean enabled;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
	
	private Boolean deleted;
}
