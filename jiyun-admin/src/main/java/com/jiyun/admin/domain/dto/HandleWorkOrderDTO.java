package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 开始处理/提交复核/关闭工单共用的入参
 */
public record HandleWorkOrderDTO(@NotNull(message = "工单id不能为空") Long woId,
                                 @Size(max = 500, message = "处理说明最大支持500个字符") String remark) {
}
