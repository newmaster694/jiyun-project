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
import com.jiyun.order.service.IOrderService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户寄件接口（任务书四类角色中的"客户"）
 * <p>
 * 客户不再是独立账号体系：它是 sys_user 里挂了 customer 角色的账号，用同一个 token 登录，
 * 所以这里必须显式按角色收口——否则任何员工 token 都能调本接口，把自己的 id 写进
 * order.customer_id 冒充客户下单。
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@SaCheckRole(value = RoleCodes.CUSTOMER, type = StpKit.SYS_USER_TYPE)
@RestController
@RequestMapping("/order/customer")
public class CustomerOrderController {
	
	private final IOrderService orderService;
	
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
