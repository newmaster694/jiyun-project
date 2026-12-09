package com.jiyun.admin.controller;

import com.jiyun.admin.common.RequestGroup;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.dto.QuerySysUserDTO;
import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.domain.vo.SysUserDetailsVO;
import com.jiyun.admin.domain.vo.SysUserVO;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.admin.service.impl.AuthService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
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
	
	@PostMapping("/login/{type}")
	public Result<Void> login(@PathVariable String type, @RequestBody AuthDTO authDTO) {
		authService.createAuthHandler(type, authDTO);
		return Result.success("登录成功");
	}
	
	/**
	 * 创建系统用户
	 *
	 * @param sysUserDTO 用户信息
	 * @return 操作成功消息
	 */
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
	@PutMapping
	public Result<Void> updateUser(@RequestBody @Validated(RequestGroup.Update.class) SysUserDTO sysUserDTO) {
		sysUserService.updateUser(sysUserDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询系统用户信息
	 */
	@GetMapping("/page")
	public Result<PageResult<SysUserVO>> getUserPage(@NotNull(message = "页码不能为空") Integer number, @NotNull(message = "每页大小不能为空") Integer limit, QuerySysUserDTO condition) {
		PageResult<SysUserVO> result = sysUserService.getUserPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取系统用户详情接口
	 *
	 * @param id 用户id
	 * @return 用户详情信息
	 */
	@GetMapping("/{id}")
	public Result<SysUserDetailsVO> getUserDetails(@PathVariable Long id) {
		SysUserDetailsVO userDetails = sysUserService.getUserDetails(id);
		return Result.success("查询成功", userDetails);
	}
}
