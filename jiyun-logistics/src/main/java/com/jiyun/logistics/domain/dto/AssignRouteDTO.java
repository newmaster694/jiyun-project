package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 派单/改派入参（任务书 2.7-(2)：支持人工调整）
 */
public record AssignRouteDTO(@NotNull(message = "方案id不能为空") Long planId,
                             Long riderId,
                             Long vehicleId) {
}
