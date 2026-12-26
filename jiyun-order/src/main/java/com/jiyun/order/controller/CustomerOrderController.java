package com.jiyun.order.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.order.domain.dto.ComplaintDTO;
import com.jiyun.order.domain.dto.CustomerOrderDTO;
import com.jiyun.order.domain.vo.OrderDetailsVO;
import com.jiyun.order.domain.vo.OrderVO;
import com.jiyun.order.service.OrderService;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 客户寄件接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@SaCheckRole(value = RoleCodes.CUSTOMER, type = StpKit.SYS_USER_TYPE)
@RestController
@RequestMapping("/order/customer")
public class CustomerOrderController {
	
	@Resource
	private OrderService orderService;
	
	/**
	 * 客户下单
	 *
	 * @return 新订单id
	 */
	@PostMapping
	public Result<Long> placeOrder(@RequestBody @Validated CustomerOrderDTO customerOrderDTO) {
		Long id = orderService.createByCustomer(customerOrderDTO);
		return Result.success("下单成功", id);
	}
	
	/**
	 * 我的订单分页
	 */
	@GetMapping("/page")
	public Result<PageResult<OrderVO>> getMyOrderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                  @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                  @RequestParam(value = "status", required = false) Byte status) {
		PageResult<OrderVO> result = orderService.getMyOrderPage(number, limit, status);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 我的订单详情（含包裹明细，校验归属）
	 */
	@GetMapping("/{id}")
	public Result<OrderDetailsVO> getMyOrderDetails(@PathVariable Long id) {
		return Result.success("查询成功", orderService.getMyOrderDetails(id));
	}
	
	/**
	 * 取消我的订单（仅待审核可取消）
	 */
	@PutMapping("/{id}/cancel")
	public Result<Void> cancelMyOrder(@PathVariable Long id) {
		orderService.cancelMyOrder(id);
		return Result.success("取消成功");
	}
	
	/**
	 * 就我的某个订单提交客诉工单
	 *
	 * @return 新工单id
	 */
	@PostMapping("/{id}/complaint")
	public Result<Long> submitComplaint(@PathVariable Long id,
	                                    @RequestBody @Validated ComplaintDTO complaintDTO) {
		Long workOrderId = orderService.submitComplaint(id, complaintDTO);
		return Result.success("提交成功", workOrderId);
	}
}
