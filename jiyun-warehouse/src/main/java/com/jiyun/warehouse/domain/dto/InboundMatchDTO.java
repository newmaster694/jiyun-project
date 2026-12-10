package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

/**
 * 入库记录人工匹配入参；parcelId 为空表示确认"无此标签"
 */
public record InboundMatchDTO(Long parcelId,
                              Long orderId,
                              @DecimalMin(value = "0", message = "申报重量不能为负数") BigDecimal declaredWeight) {
}
