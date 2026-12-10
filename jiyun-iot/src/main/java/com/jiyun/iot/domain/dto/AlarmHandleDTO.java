package com.jiyun.iot.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 告警处理入参：目标状态（1处理中 2已处理 3已忽略）+ 处理备注
 */
public record AlarmHandleDTO(@NotNull(message = "告警id不能为空") Long alarmId,
                             @NotNull(message = "目标状态不能为空") Byte status,
                             @Size(max = 255, message = "处理备注最大支持255个字符") String remark) {
}
