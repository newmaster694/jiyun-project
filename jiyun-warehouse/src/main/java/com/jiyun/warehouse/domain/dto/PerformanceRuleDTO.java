package com.jiyun.warehouse.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PerformanceRuleDTO(Long id,
                                 @NotBlank(message = "指标不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                                 @Size(max = 50, message = "指标最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String metric,
                                 @DecimalMin(value = "0", message = "达标下限不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal minValue,
                                 @DecimalMin(value = "0", message = "预警线不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal warnValue,
                                 @NotNull(message = "权重不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                                 @DecimalMin(value = "0", message = "权重不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal weight,
                                 Boolean enabled) {
}
