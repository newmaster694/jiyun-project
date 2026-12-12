package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.admin.service.impl.AuthService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 系统用户管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/sys/user")
public class SysUserController {
	
	private final ISysUserService sysUserService;
	
	private final AuthService authService;
	
	@OperLog(module = "认证", type = OperationType.LOGIN, content = "系统用户登录")
	@PostMapping("/login/{type}")
	public Result<Void> login(@PathVariable String type, @RequestBody AuthDTO authDTO) {
		authService.createAuthHandler(type, authDTO);
		return Result.success("登录成功");
	}
	
	/**
	 * 退出登录
	 */
	@OperLog(module = "认证", type = OperationType.LOGOUT, content = "系统用户退出登录")
	@PostMapping("/logout")
	public Result<Void> logout() {
		StpKit.SYS_USER.logout();
		return Result.success("退出成功");
	}
	
	/**
	 * 获取当前登录用户的详情信息
	 */
	@GetMapping("/me")
	public Result<SysUserDetailsVO> getCurrentUser() {
		SysUserDetailsVO userDetails = sysUserService.getUserDetails(StpKit.SYS_USER.getLoginIdAsLong());
		return Result.success("查询成功", userDetails);
	}
	
	/**
	 * 创建系统用户
	 *
	 * @param sysUserDTO 用户信息
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.CREATE, content = "创建系统用户")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createUser(@RequestBody @Validated(RequestGroup.Insert.class) SysUserDTO sysUserDTO) {
		sysUserService.addSysUser(sysUserDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 删除系统用户资料
	 *
	 * @param ids 系统用户id
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.DELETE, content = "删除系统用户")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> removeUser(@RequestParam("ids") @NotEmpty(message = "传入的id值不能为空") List<Long> ids) {
		sysUserService.removeUser(ids);
		return Result.success("操作成功");
	}
	
	/**
	 * 更新系统用户资料
	 *
	 * @return 操作成功消息
	 */
	@OperLog(module = "系统用户", type = OperationType.UPDATE, content = "更新系统用户资料")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateUser(@RequestBody @Validated(RequestGroup.Update.class) SysUserDTO sysUserDTO) {
		sysUserService.updateUser(sysUserDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询系统用户信息
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/page")
	public Result<PageResult<SysUserVO>> getUserPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number, @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit, QuerySysUserDTO condition) {
		PageResult<SysUserVO> result = sysUserService.getUserPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取系统用户详情接口
	 *
	 * @param id 用户id
	 * @return 用户详情信息
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/{id}")
	public Result<SysUserDetailsVO> getUserDetails(@PathVariable Long id) {
		SysUserDetailsVO userDetails = sysUserService.getUserDetails(id);
		return Result.success("查询成功", userDetails);
	}
}
