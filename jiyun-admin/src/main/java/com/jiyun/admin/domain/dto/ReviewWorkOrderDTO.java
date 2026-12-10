package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewWorkOrderDTO(@NotNull(message = "工单id不能为空") Long woId,
                                 @NotNull(message = "复核结论不能为空") Boolean pass,
                                 @Size(max = 255, message = "复核意见最大支持255个字符") String reviewRemark) {
}
