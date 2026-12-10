package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotNull;

public record WaybillCreateDTO(@NotNull(message = "包裹id不能为空") Long parcelId,
                               @NotNull(message = "订单id不能为空") Long orderId) {
}
