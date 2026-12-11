package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 客户自助提交客诉工单的内部入参（由 jiyun-order 转发）。
 * <p>
 * customerId 与 warehouseId 都由订单服务给出：它手里有订单，能确认这个工单确实属于
 * 提交人、也应该归到哪个仓库。admin 侧不重复查订单，避免为一次校验引入 admin→order 的
 * 服务依赖。
 */
public record CustomerWorkOrderDTO(@NotNull(message = "客户id不能为空") Long customerId,
                                   @NotNull(message = "关联订单id不能为空") Long orderId,
                                   Long warehouseId,
                                   @NotBlank(message = "工单标题不能为空")
                                   @Size(max = 200, message = "工单标题最大支持200个字符") String title,
                                   @Size(max = 1000, message = "异常描述最大支持1000个字符") String content) {
}
