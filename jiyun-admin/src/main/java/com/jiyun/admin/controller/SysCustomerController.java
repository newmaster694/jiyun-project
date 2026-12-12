package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.CustomerDTO;
import com.jiyun.admin.domain.dto.QueryCustomerDTO;
import com.jiyun.admin.domain.vo.CustomerVO;
import com.jiyun.admin.service.ICustomerService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 客户管理接口（管理端），走员工会话体系
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
@RestController
@RequestMapping("/sys/customer")
public class SysCustomerController {
	
	private final ICustomerService customerService;
	
	/**
	 * 创建客户
	 *
	 * @param customerDTO 客户信息
	 * @return 操作成功消息
	 */
	@OperLog(module = "客户管理", type = OperationType.CREATE, content = "创建客户")
	@PostMapping
	public Result<Void> createCustomer(@RequestBody @Validated(RequestGroup.Insert.class) CustomerDTO customerDTO) {
		customerService.addCustomer(customerDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 删除客户
	 *
	 * @param ids 客户id列表
	 * @return 操作成功消息
	 */
	@OperLog(module = "客户管理", type = OperationType.DELETE, content = "删除客户")
	@DeleteMapping
	public Result<Void> removeCustomer(@RequestParam("ids") @NotEmpty(message = "传入的id值不能为空") List<Long> ids) {
		customerService.removeCustomer(ids);
		return Result.success("操作成功");
	}
	
	/**
	 * 更新客户资料
	 *
	 * @return 操作成功消息
	 */
	@OperLog(module = "客户管理", type = OperationType.UPDATE, content = "更新客户资料")
	@PutMapping
	public Result<Void> updateCustomer(@RequestBody @Validated(RequestGroup.Update.class) CustomerDTO customerDTO) {
		customerService.updateCustomer(customerDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询客户信息
	 */
	@GetMapping("/page")
	public Result<PageResult<CustomerVO>> getCustomerPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                      @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                      QueryCustomerDTO condition) {
		PageResult<CustomerVO> result = customerService.getCustomerPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取客户详情
	 *
	 * @param id 客户id
	 * @return 客户详情信息
	 */
	@GetMapping("/{id}")
	public Result<CustomerVO> getCustomerDetails(@PathVariable Long id) {
		CustomerVO customer = customerService.getCustomerDetails(id);
		return Result.success("查询成功", customer);
	}
}
