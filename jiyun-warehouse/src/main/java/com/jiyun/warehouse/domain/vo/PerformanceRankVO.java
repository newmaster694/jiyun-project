package com.jiyun.warehouse.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 绩效排行榜行（按综合得分降序）
 */
@Data
public class PerformanceRankVO {
	private Long userId;
	private Integer pickCount;
	private Integer sortCount;
	private Integer sortCorrect;
	private Integer inboundCount;
	private BigDecimal sortAccuracy;
	private BigDecimal score;
}
