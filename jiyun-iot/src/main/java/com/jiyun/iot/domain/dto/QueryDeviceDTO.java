package com.jiyun.iot.domain.dto;

public record QueryDeviceDTO(String deviceCode, String deviceName, Byte deviceType, Long warehouseId,
                             Byte onlineStatus, Byte runStatus) {
}
