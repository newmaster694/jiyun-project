package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 称重回写入参（warehouse 入库质检匹配成功后调用，任务书 2.2-(3)）
 */
public record ParcelWeighDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                             @NotNull(message = "实测重量不能为空")
                             @DecimalMin(value = "0", message = "实测重量不能为负数") BigDecimal actualWeight,
                             Long locationId) {
}
