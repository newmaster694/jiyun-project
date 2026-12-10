package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 面单内容推送到 OLED 显示设备入参（经 IoT 服务 MQTT 下发）
 */
public record WaybillOledPushDTO(@NotNull(message = "面单id不能为空") Long waybillId,
                                 @NotNull(message = "OLED设备id不能为空") Long oledDeviceId) {
}
