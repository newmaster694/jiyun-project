package com.jiyun.iot.feign.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * warehouse 服务入库质检上报入参（与 jiyun-warehouse 的 InboundReportDTO 对齐）
 */
public record InboundReportRequest(Long deviceId,
                                   String rfidTag,
                                   BigDecimal weight,
                                   LocalDateTime deviceTime,
                                   Long parcelId,
                                   Long orderId,
                                   BigDecimal declaredWeight) {
}
