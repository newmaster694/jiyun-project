package com.jiyun.admin.controller;

import com.jiyun.admin.domain.dto.SysUserDTO;
import com.jiyun.admin.service.ISysUserService;
import com.jiyun.common.model.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/sys-user")
public class SysUserController {
	
	private final ISysUserService sysUserService;
	
	/**
	 * 创建系统用户
	 *
	 * @param sysUserDTO 用户信息
	 * @return 操作成功消息
	 */
	@PostMapping
	public Result<Void> createUser(@RequestBody @Valid SysUserDTO sysUserDTO) {
		sysUserService.addSysUser(sysUserDTO);
		return Result.success("操作成功");
	}
}
