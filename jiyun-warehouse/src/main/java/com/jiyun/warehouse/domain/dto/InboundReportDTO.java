package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 入库质检设备上报入参（任务书 2.2：称重+RFID 上报）
 */
public record InboundReportDTO(@NotNull(message = "设备id不能为空") Long deviceId,
                               @NotBlank(message = "RFID标签不能为空") String rfidTag,
                               @NotNull(message = "实测重量不能为空")
                               @DecimalMin(value = "0", message = "实测重量不能为负数") BigDecimal weight,
                               LocalDateTime deviceTime,
                               Long parcelId,
                               Long orderId,
                               @DecimalMin(value = "0", message = "申报重量不能为负数") BigDecimal declaredWeight) {
}
