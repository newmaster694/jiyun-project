package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/**
 * 途经点人工重排入参：stopIds 按新的配送顺序排列，重排后重算里程与 ETA
 */
public record ReorderStopsDTO(@NotNull(message = "方案id不能为空") Long planId,
                              @NotNull(message = "出发仓库经度不能为空")
                              @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]")
                              @DecimalMax(value = "180", message = "经度取值范围为[-180,180]") BigDecimal warehouseLng,
                              @NotNull(message = "出发仓库纬度不能为空")
                              @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]")
                              @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]") BigDecimal warehouseLat,
                              @NotEmpty(message = "途经点顺序不能为空") List<Long> stopIds) {
}
