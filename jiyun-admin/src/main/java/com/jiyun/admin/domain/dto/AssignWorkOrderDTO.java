package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AssignWorkOrderDTO(@NotNull(message = "工单id不能为空") Long woId,
                                 @NotNull(message = "处理人不能为空") Long assigneeId,
                                 LocalDateTime deadline,
                                 @Size(max = 500, message = "处理说明最大支持500个字符") String remark) {
}
