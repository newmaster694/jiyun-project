package com.jiyun.admin.controller;

import com.jiyun.admin.domain.dto.SysRoleDTO;
import com.jiyun.admin.service.ISysRoleService;
import com.jiyun.common.model.Result;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统角色管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/sys/role")
public class SysRoleController {
	
	private final ISysRoleService sysRoleService;
	
	/**
	 * 添加角色接口
	 *
	 * @param sysRoleDTO 角色信息
	 * @return 操作成功消息
	 */
	@PostMapping
	public Result<Void> createRole(@RequestBody SysRoleDTO sysRoleDTO) {
		sysRoleService.createRole(sysRoleDTO);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新角色接口
	 *
	 * @param sysRoleDTO 角色信息
	 * @return 操作成功消息
	 */
	@PutMapping
	public Result<Void> updateRole(@RequestBody SysRoleDTO sysRoleDTO) {
		sysRoleService.updateRole(sysRoleDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除角色接口
	 *
	 * @param ids 角色id
	 * @return 操作成功消息
	 */
	@DeleteMapping
	public Result<Void> deleteRole(@RequestParam("ids") @NotNull(message = "删除的id值不能为空") List<Long> ids) {
		sysRoleService.deleteRole(ids);
		return Result.success("删除成功");
	}
}
