package com.jiyun.iot.domain.dto;

public record QueryNotifyDTO(String channel, Byte sendStatus, Byte readFlag, Long alarmId) {
}
