package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 入库/出库操作入参
 */
public record StockChangeDTO(@NotNull(message = "库存id不能为空") Long inventoryId,
                             @NotNull(message = "数量不能为空") @Min(value = 1, message = "数量最小为1") Integer quantity,
                             Long parcelId,
                             @Size(max = 255, message = "备注最大支持255个字符") String remark) {
}
