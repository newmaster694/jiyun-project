package com.jiyun.logistics.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 途经点操作入参（到达/签收/异常）
 */
public record StopActionDTO(@NotNull(message = "途经点id不能为空") Long stopId,
                            @Size(max = 255, message = "说明最大支持255个字符") String remark) {
}
