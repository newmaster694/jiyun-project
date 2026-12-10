package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.NotBlank;

public record DeviceHeartbeatDTO(@NotBlank(message = "设备编号不能为空") String deviceCode) {
}
