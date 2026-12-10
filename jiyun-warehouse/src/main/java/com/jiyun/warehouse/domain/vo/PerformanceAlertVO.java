package com.jiyun.warehouse.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 绩效预警行（任务书 2.9-(3)：指标低于预警线提示，管理员介入）
 */
@Data
@AllArgsConstructor
public class PerformanceAlertVO {
	private Long userId;
	private String metric;
	/**
	 * 当前指标值
	 */
	private BigDecimal value;
	/**
	 * 预警线
	 */
	private BigDecimal warnValue;
}
