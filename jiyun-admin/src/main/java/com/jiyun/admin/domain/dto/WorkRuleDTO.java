package com.jiyun.admin.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkRuleDTO(Long id,
                          @NotBlank(message = "规则名不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                          @Size(max = 100, message = "规则名最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String ruleName,
                          @NotBlank(message = "条件表达式不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                          @Size(max = 500, message = "条件表达式最大支持500个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String conditionExpr,
                          @NotNull(message = "工单类型不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Byte woType,
                          Byte priority,
                          String autoAssignRole,
                          Boolean printLabel,
                          Boolean enabled) {
}
