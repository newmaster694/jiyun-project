package com.jiyun.admin.controller;

import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.dto.CustomerDTO;
import com.jiyun.admin.domain.vo.CustomerVO;
import com.jiyun.admin.service.ICustomerService;
import com.jiyun.admin.service.impl.AuthService;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户端自助接口，走客户端会话体系
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/customer")
public class CustomerController {
	
	private final ICustomerService customerService;
	
	private final AuthService authService;
	
	/**
	 * 客户登录
	 */
	@OperLog(module = "认证", type = OperationType.LOGIN, content = "客户登录")
	@PostMapping("/login")
	public Result<Void> login(@RequestBody AuthDTO authDTO) {
		authService.createAuthHandler("customer", authDTO);
		return Result.success("登录成功");
	}
	
	/**
	 * 客户注册（角色默认为个人）
	 */
	@OperLog(module = "客户", type = OperationType.CREATE, content = "客户注册")
	@PostMapping("/register")
	public Result<Void> register(@RequestBody @Validated(RequestGroup.Insert.class) CustomerDTO customerDTO) {
		customerService.addCustomer(customerDTO);
		return Result.success("注册成功");
	}
	
	/**
	 * 客户退出登录
	 */
	@OperLog(module = "认证", type = OperationType.LOGOUT, content = "客户退出登录")
	@PostMapping("/logout")
	public Result<Void> logout() {
		StpKit.CUSTOMER.logout();
		return Result.success("退出成功");
	}
	
	/**
	 * 获取当前登录客户的个人信息
	 */
	@GetMapping("/me")
	public Result<CustomerVO> getCurrentCustomer() {
		CustomerVO customer = customerService.getCustomerDetails(StpKit.CUSTOMER.getLoginIdAsLong());
		return Result.success("查询成功", customer);
	}
}
