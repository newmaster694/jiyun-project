package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 按 id 批量取用户展示信息（给前端把列表里的主键翻成姓名用）。
 * <p>
 * 限量是为了让一个接口只能服务一页数据：不卡上限的话，
 * 登录级调用方就能拿任意长度的 id 列表把全表姓名拖走。
 */
public record UserBriefDTO(@NotEmpty(message = "用户id不能为空")
                           @Size(max = 200, message = "单次最多查询200个用户") List<Long> ids) {
}
