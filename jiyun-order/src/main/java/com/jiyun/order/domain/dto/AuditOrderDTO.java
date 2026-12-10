package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 订单审核入参：pass=false 时订单转入已取消
 */
public record AuditOrderDTO(@NotNull(message = "订单id不能为空") Long orderId,
                            @NotNull(message = "审核结论不能为空") Boolean pass,
                            @Size(max = 255, message = "备注最大支持255个字符") String remark) {
}
