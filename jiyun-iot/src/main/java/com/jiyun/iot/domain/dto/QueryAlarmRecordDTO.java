package com.jiyun.iot.domain.dto;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

public record QueryAlarmRecordDTO(Byte sourceType, Byte alarmLevel, Byte status, Long deviceId, Long warehouseId,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime beginTime,
                                  @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
}
