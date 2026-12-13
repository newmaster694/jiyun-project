package com.jiyun.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 按仓库批量换绑员工。
 * <p>
 * 之所以带上 roleCode：一个仓库下可能同时挂着仓管员和设备运维，
 * 换绑要能「全量替换某个岗位的人员」而不牵连其它岗位，
 * 所以差异只在「持有该角色的用户」里算。
 */
public record WarehouseBindingDTO(@NotNull(message = "仓库id不能为空") Long warehouseId,
                                  @NotBlank(message = "角色码不能为空") String roleCode,
                                  List<Long> userIds) {
	
	public List<Long> userIdsOrEmpty() {
		return userIds == null ? List.of() : userIds;
	}
}
