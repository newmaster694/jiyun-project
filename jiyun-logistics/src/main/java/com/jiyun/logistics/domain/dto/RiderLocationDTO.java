package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * 骑手位置上报（模拟定位，供地图实时展示）
 */
public record RiderLocationDTO(@NotNull(message = "骑手id不能为空") Long riderId,
                               @NotNull(message = "经度不能为空")
                               @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]")
                               @DecimalMax(value = "180", message = "经度取值范围为[-180,180]") BigDecimal lng,
                               @NotNull(message = "纬度不能为空")
                               @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]")
                               @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]") BigDecimal lat) {
}
