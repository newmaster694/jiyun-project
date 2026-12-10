package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 移库操作入参：把源库存的一部分移动到目标库位（目标库位无此SKU时自动建档）
 */
public record StockTransferDTO(@NotNull(message = "源库存id不能为空") Long fromInventoryId,
                               @NotNull(message = "目标库位不能为空") Long toLocationId,
                               @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量最小为1") Integer quantity,
                               @Size(max = 255, message = "备注最大支持255个字符") String remark) {
}
