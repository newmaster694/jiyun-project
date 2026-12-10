package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 路径规划的配送点明细（前端从订单服务取收货信息后组装）
 */
public record RouteStopItemDTO(@NotNull(message = "订单id不能为空") Long orderId,
                               @NotBlank(message = "配送地址不能为空")
                               @Size(max = 255, message = "配送地址最大支持255个字符") String address,
                               @NotNull(message = "收货地经度不能为空")
                               @DecimalMin(value = "-180", message = "经度取值范围为[-180,180]")
                               @DecimalMax(value = "180", message = "经度取值范围为[-180,180]") BigDecimal longitude,
                               @NotNull(message = "收货地纬度不能为空")
                               @DecimalMin(value = "-90", message = "纬度取值范围为[-90,90]")
                               @DecimalMax(value = "90", message = "纬度取值范围为[-90,90]") BigDecimal latitude,
                               @DecimalMin(value = "0", message = "载重不能为负数") BigDecimal weight) {
}
