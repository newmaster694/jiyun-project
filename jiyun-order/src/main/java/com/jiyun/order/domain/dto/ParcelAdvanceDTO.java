package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 包裹状态推进入参（服务间内部接口）：action 为 ParcelAction 枚举名
 */
public record ParcelAdvanceDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                               @NotBlank(message = "流转动作不能为空") String action,
                               Long locationId,
                               @Min(value = 1, message = "分拣通道取值范围为1-3")
                               @Max(value = 3, message = "分拣通道取值范围为1-3") Byte sortChannel) {
}
