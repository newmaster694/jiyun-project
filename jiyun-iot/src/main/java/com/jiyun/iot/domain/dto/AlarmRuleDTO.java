package com.jiyun.iot.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AlarmRuleDTO(Long id,
                           @NotBlank(message = "规则名称不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Size(max = 100, message = "规则名称最大支持100个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String ruleName,
                           @NotNull(message = "告警源不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Byte sourceType,
                           @NotBlank(message = "监测指标不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Size(max = 50, message = "监测指标最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String metric,
                           @NotBlank(message = "比较符不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Pattern(regexp = ">|>=|<|<=|=", message = "比较符只能为 > >= < <= =", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String compareOp,
                           @NotNull(message = "阈值不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) BigDecimal threshold,
                           @Min(value = 0, message = "持续时间不能为负数", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Integer durationSec,
                           @NotNull(message = "告警级别不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Byte alarmLevel,
                           @NotBlank(message = "通知渠道不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                           @Pattern(regexp = "(SITE|EMAIL|SMS|BUZZER)(,(SITE|EMAIL|SMS|BUZZER))*",
                                   message = "通知渠道只能为 SITE/EMAIL/SMS/BUZZER 的逗号分隔组合",
                                   groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String notifyChannels,
                           Long deviceId,
                           Boolean enabled) {
}
