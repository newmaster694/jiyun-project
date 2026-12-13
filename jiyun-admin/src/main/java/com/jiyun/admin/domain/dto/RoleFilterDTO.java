package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 筛出「这批人里谁挂了某角色」（服务间内部接口用）。
 * <p>
 * 做成批量而不是单个，是因为 Excel 导入一次要校验几十上百行，
 * 逐行调过去会把建单耗时拖成几十次远程调用。
 */
public record RoleFilterDTO(@NotEmpty(message = "用户id不能为空")
                            @Size(max = 1000, message = "单次最多校验1000个用户") List<Long> userIds,
                            @NotBlank(message = "角色码不能为空") String roleCode) {
}
