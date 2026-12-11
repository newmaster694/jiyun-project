package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 手动创建工单入参；assigneeId 不为空时创建后直接完成分配
 */
public record CreateWorkOrderDTO(@NotNull(message = "工单类型不能为空") Byte woType,
                                 @NotBlank(message = "工单标题不能为空")
                                 @Size(max = 200, message = "工单标题最大支持200个字符") String title,
                                 @Size(max = 1000, message = "异常描述最大支持1000个字符") String content,
                                 Long ruleId,
                                 Long alarmId,
                                 String bizType,
                                 Long bizId,
                                 Long warehouseId,
                                 Byte priority,
                                 Long assigneeId,
                                 LocalDateTime deadline) {
}
