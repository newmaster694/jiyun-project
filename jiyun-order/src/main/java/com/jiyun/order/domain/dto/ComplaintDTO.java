package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 客户就自己的订单提交客诉工单
 */
public record ComplaintDTO(@NotBlank(message = "工单标题不能为空")
                           @Size(max = 200, message = "工单标题最大支持200个字符") String title,
                           @Size(max = 1000, message = "异常描述最大支持1000个字符") String content) {
}
