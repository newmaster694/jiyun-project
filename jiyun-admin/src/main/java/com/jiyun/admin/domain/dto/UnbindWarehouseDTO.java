package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 删仓库时要解除归属的仓库 id 集合（服务间内部接口用）。
 * <p>
 * 与 {@link WarehouseBindingDTO} 是两个动作：换绑按角色算差异、只动某个岗位的人；
 * 删仓库则无条件清空这些仓库下的所有人，因为仓库本身已经不存在了，
 * 留着 warehouse_id 只会让人群落到「登录后什么都查不到」的状态。
 */
public record UnbindWarehouseDTO(@NotEmpty(message = "仓库id不能为空") List<Long> warehouseIds) {
}
