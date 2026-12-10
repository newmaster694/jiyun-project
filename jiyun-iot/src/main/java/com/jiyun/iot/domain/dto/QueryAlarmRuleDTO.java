package com.jiyun.iot.domain.dto;

public record QueryAlarmRuleDTO(String ruleName, Byte sourceType, Byte alarmLevel, Boolean enabled) {
}
