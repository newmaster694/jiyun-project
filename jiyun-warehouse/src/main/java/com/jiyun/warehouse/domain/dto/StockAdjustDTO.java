package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 盘点调整入参：提交实盘数量，系统按差值调整并记录流水
 */
public record StockAdjustDTO(@NotNull(message = "库存id不能为空") Long inventoryId,
                             @NotNull(message = "实盘数量不能为空") @Min(value = 0, message = "实盘数量不能为负数") Integer actualQuantity,
                             @Size(max = 255, message = "备注最大支持255个字符") String remark) {
}
