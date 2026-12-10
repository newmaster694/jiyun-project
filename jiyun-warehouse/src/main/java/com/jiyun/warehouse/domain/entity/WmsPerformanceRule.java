package com.jiyun.warehouse.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 绩效阈值规则表
 */
@Data
@TableName(value = "wms_performance_rule")
public class WmsPerformanceRule {
	
	@TableId(value = "id", type = IdType.AUTO)
	private Long id;
	
	/**
	 * 指标 pick_count/sort_accuracy/avg_response_sec
	 */
	private String metric;
	
	/**
	 * 达标下限
	 */
	private BigDecimal minValue;
	
	/**
	 * 预警线(低于则推送管理员)
	 */
	private BigDecimal warnValue;
	
	/**
	 * 综合得分权重
	 */
	private BigDecimal weight;
	
	private Boolean enabled;
	
	@TableField(fill = FieldFill.INSERT)
	private LocalDateTime createTime;
	
	@TableField(fill = FieldFill.INSERT_UPDATE)
	private LocalDateTime updateTime;
}
