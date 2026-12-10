package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 环境数据上报入参（设备直连 REST 或 MQTT warehouse/env/{nodeId} 桥接）
 */
public record EnvReportDTO(@NotNull(message = "设备id不能为空") Long deviceId,
                           @DecimalMin(value = "-40", message = "温度超出合理范围") BigDecimal temperature,
                           @DecimalMin(value = "0", message = "湿度不能为负数") BigDecimal humidity,
                           @DecimalMin(value = "0", message = "烟雾浓度不能为负数") Integer smoke,
                           @DecimalMin(value = "0", message = "光照不能为负数") Integer light,
                           LocalDateTime deviceTime,
                           Boolean abnormal) {
}
