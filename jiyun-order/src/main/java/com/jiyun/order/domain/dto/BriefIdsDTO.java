package com.jiyun.order.domain.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 按 id 批量取简报（前端把列表里的主键翻成单号用）。
 * <p>
 * 卡 200 个上限：一页最多 10 条记录，去重后远小于这个数，
 * 不设上限的话调用方可以拿任意长的 id 列表整表拖走单号。
 */
public record BriefIdsDTO(@NotEmpty(message = "id不能为空")
                          @Size(max = 200, message = "单次最多查询200个id") List<Long> ids) {
}
