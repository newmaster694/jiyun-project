package com.jiyun.logistics.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/**
 * 路径规划入参（任务书 2.7：多点配送地址经纬度 + VRP/TSP 优化）
 */
public record RoutePlanCreateDTO(@NotNull(message = "出发仓库不能为空") Long warehouseId,
                                 @NotNull(message = "出发仓库经度不能为空")
                                 @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]")
                                 @DecimalMax(value = "180", message = "经度取值范围为[-180,180]") BigDecimal warehouseLng,
                                 @NotNull(message = "出发仓库纬度不能为空")
                                 @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]")
                                 @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]") BigDecimal warehouseLat,
                                 Long riderId,
                                 Long vehicleId,
                                 String algorithm,
                                 Byte triggerSource,
                                 Long deviceId,
                                 @NotEmpty(message = "至少需要一个配送点") @Valid List<RouteStopItemDTO> stops) {
}
