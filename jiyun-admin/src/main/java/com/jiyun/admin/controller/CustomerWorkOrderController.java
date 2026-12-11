package com.jiyun.admin.controller;

import com.jiyun.admin.domain.vo.WorkOrderDetailsVO;
import com.jiyun.admin.domain.vo.WorkOrderVO;
import com.jiyun.admin.service.IWorkOrderService;
import com.jiyun.admin.utils.StpCustomerUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 客户查看自己工单的接口（客户会话）。
 * <p>
 * 提交入口不在这里：客诉工单必须绑定订单并校验归属，那段逻辑在 jiyun-order 的
 * {@code /order/customer/{id}/complaint}，校验完由订单服务转发到本服务的内部接口落库。
 * 本类只负责读，且只读得出自己发起的工单。
 * <p>
 * 网关按路径前缀把 {@code /work/order/customer/**} 归到客户会话校验分支，
 * 见 jiyun-gateway 的 GatewayAuthConfig。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/work/order/customer")
public class CustomerWorkOrderController {
	
	private final IWorkOrderService workOrderService;
	
	/**
	 * 我的工单分页
	 */
	@GetMapping("/page")
	public Result<PageResult<WorkOrderVO>> getMyWorkOrderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                          @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                          @RequestParam(value = "status", required = false) Byte status) {
		Long customerId = StpCustomerUtil.getLoginIdAsLong();
		return Result.success("查询成功", workOrderService.getMyWorkOrderPage(number, limit, status, customerId));
	}
	
	/**
	 * 我的工单详情（含流转轨迹）
	 */
	@GetMapping("/{id}")
	public Result<WorkOrderDetailsVO> getMyWorkOrderDetails(@PathVariable Long id) {
		Long customerId = StpCustomerUtil.getLoginIdAsLong();
		return Result.success("查询成功", workOrderService.getMyWorkOrderDetails(id, customerId));
	}
}
