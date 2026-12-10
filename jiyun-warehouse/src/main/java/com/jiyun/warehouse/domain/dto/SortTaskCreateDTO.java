package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.NotNull;

public record SortTaskCreateDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                                @NotNull(message = "分拣设备id不能为空") Long deviceId,
                                @NotNull(message = "目标通道号不能为空") Byte channelNo) {
}
