package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 绩效活动增量上报入参：各计数为本次增量（非累计值），
 * 系统按 (userId, 当天, 当前小时) 原子累加，avgResponseSec 为最近一次上报的平均响应秒数
 */
public record PerformanceRecordDTO(@NotNull(message = "用户id不能为空") Long userId,
                                   @Min(value = 0, message = "增量不能为负数") Integer pickCount,
                                   @Min(value = 0, message = "增量不能为负数") Integer sortCount,
                                   @Min(value = 0, message = "增量不能为负数") Integer sortCorrect,
                                   @Min(value = 0, message = "增量不能为负数") Integer inboundCount,
                                   @Min(value = 0, message = "响应时长不能为负数") Integer avgResponseSec) {
}
