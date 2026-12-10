package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 设备 OTA 升级进度回报（2升级中 3成功 4失败）
 */
public record OtaReportDTO(@NotNull(message = "OTA记录id不能为空") Long otaId,
                           @NotNull(message = "升级状态不能为空")
                           @Min(value = 2, message = "回报状态只能为2升级中/3成功/4失败")
                           @Max(value = 4, message = "回报状态只能为2升级中/3成功/4失败") Byte status,
                           @Size(max = 255, message = "失败原因最大支持255个字符") String failReason) {
}
