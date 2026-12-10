package com.jiyun.admin.domain.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record QueryWorkOrderDTO(String orderNo,
                                Byte woType,
                                Byte status,
                                Byte priority,
                                Long assigneeId,
                                String bizType,
                                Long bizId,
                                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
                                @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
}
