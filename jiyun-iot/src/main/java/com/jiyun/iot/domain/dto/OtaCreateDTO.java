package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OtaCreateDTO(@NotNull(message = "设备id不能为空") Long deviceId,
                           @NotBlank(message = "目标固件版本不能为空")
                           @Size(max = 30, message = "固件版本最大支持30个字符") String targetVer,
                           @NotBlank(message = "固件包地址不能为空")
                           @Size(max = 255, message = "固件包地址最大支持255个字符") String firmwareUrl) {
}
