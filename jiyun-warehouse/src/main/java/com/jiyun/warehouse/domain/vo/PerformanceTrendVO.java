package com.jiyun.warehouse.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 绩效趋势行（个人按天汇总）
 */
@Data
public class PerformanceTrendVO {
	private LocalDate statDate;
	private Integer pickCount;
	private Integer sortCount;
	private Integer sortCorrect;
	private Integer inboundCount;
	private BigDecimal sortAccuracy;
	private BigDecimal score;
}
