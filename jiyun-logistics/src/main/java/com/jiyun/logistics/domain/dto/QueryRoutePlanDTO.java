package com.jiyun.logistics.domain.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record QueryRoutePlanDTO(String planNo, Long warehouseId, Long riderId, Byte status,
                                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
                                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
}
