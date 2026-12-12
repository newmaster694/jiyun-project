package com.jiyun.warehouse.domain.dto;

import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SortChannelDTO(Long id,
                             @NotNull(message = "分拣设备id不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Long deviceId,
                             @NotNull(message = "通道号不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                             @Min(value = 1, message = "通道号取值范围为1-3", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                             @Max(value = 3, message = "通道号取值范围为1-3", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) Byte channelNo,
                             @NotBlank(message = "通道名称不能为空", groups = {RequestGroup.Insert.class, RequestGroup.Update.class})
                             @Size(max = 50, message = "通道名称最大支持50个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String channelName,
                             @Size(max = 255, message = "分拣规则最大支持255个字符", groups = {RequestGroup.Insert.class, RequestGroup.Update.class}) String destRule,
                             Byte status) {
}
