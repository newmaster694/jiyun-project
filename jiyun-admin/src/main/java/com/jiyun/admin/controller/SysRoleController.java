package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.service.ISysRoleService;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统角色管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
@RestController
@RequestMapping("/sys/role")
public class SysRoleController {
	
	private final ISysRoleService sysRoleService;
	
	/**
	 * 添加角色接口
	 *
	 * @param sysRole 角色信息
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统角色", type = OperationType.CREATE, content = "添加角色")
	@PostMapping
	public Result<Void> createRole(@RequestBody @Validated SysRole sysRole) {
		sysRoleService.createRole(sysRole);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新角色接口
	 *
	 * @param sysRole 角色信息
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统角色", type = OperationType.UPDATE, content = "更新角色")
	@PutMapping
	public Result<Void> updateRole(@RequestBody @Validated SysRole sysRole) {
		sysRoleService.updateRole(sysRole);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除角色接口
	 *
	 * @param ids 角色id
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统角色", type = OperationType.DELETE, content = "删除角色")
	@DeleteMapping
	public Result<Void> deleteRole(@RequestParam("ids") @NotNull(message = "删除的id值不能为空") List<Long> ids) {
		sysRoleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 获取角色列表接口
	 *
	 * @return 角色列表
	 */
	@GetMapping("/list")
	public Result<List<SysRole>> getRoleList() {
		List<SysRole> list = sysRoleService.list();
		return Result.success("查询成功", list);
	}
	
	/**
	 * 获取角色详情信息接口
	 *
	 * @return 角色详情信息
	 */
	@GetMapping("/{id}")
	public Result<SysRole> getRoleDetails(@PathVariable Long id) {
		SysRole result = sysRoleService.getById(id);
		return Result.success("查询成功", result);
	}
}
