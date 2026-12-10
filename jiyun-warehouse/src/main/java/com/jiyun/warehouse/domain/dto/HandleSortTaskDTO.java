package com.jiyun.warehouse.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 分拣任务回报/操作共用入参（start/finish/jam/intervene/cancel）
 */
public record HandleSortTaskDTO(@NotNull(message = "任务id不能为空") Long taskId,
                                @Size(max = 255, message = "说明最大支持255个字符") String reason) {
}
