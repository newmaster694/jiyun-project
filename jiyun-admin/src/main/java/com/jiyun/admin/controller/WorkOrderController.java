package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.AssignWorkOrderDTO;
import com.jiyun.admin.domain.dto.CreateWorkOrderDTO;
import com.jiyun.admin.domain.dto.CustomerWorkOrderDTO;
import com.jiyun.admin.domain.dto.HandleWorkOrderDTO;
import com.jiyun.admin.domain.dto.QueryWorkOrderDTO;
import com.jiyun.admin.domain.dto.ReviewWorkOrderDTO;
import com.jiyun.admin.domain.dto.TriggerWorkOrderDTO;
import com.jiyun.admin.domain.vo.WorkOrderDetailsVO;
import com.jiyun.admin.domain.vo.WorkOrderStatsVO;
import com.jiyun.admin.domain.vo.WorkOrderVO;
import com.jiyun.admin.service.IWorkOrderService;
import com.jiyun.admin.service.IWorkOrderTriggerService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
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

import java.util.List;

/**
 * 物流异常工单接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/work/order")
public class WorkOrderController {
	
	private final IWorkOrderService workOrderService;
	
	private final IWorkOrderTriggerService workOrderTriggerService;
	
	/**
	 * 手动创建工单
	 *
	 * @return 新工单id
	 */
	@OperLog(module = "异常工单", type = OperationType.CREATE, content = "手动创建工单")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createWorkOrder(@RequestBody @Validated CreateWorkOrderDTO createWorkOrderDTO) {
		Long id = workOrderService.createWorkOrder(createWorkOrderDTO);
		return Result.success("创建成功", id);
	}
	
	/**
	 * 规则引擎自动建单：接收业务模块上报的异常事实数据，命中规则后自动创建工单
	 *
	 * @return 创建的工单id列表
	 */
	@OperLog(module = "异常工单", type = OperationType.CREATE, content = "规则引擎自动建单")
	@PostMapping("/trigger")
	public Result<List<Long>> triggerByRules(@RequestBody @Validated TriggerWorkOrderDTO triggerWorkOrderDTO) {
		List<Long> ids = workOrderTriggerService.triggerByRules(triggerWorkOrderDTO);
		return Result.success("触发成功", ids);
	}
	
	/**
	 * 客户客诉工单落库（服务间内部接口，Same-Token 鉴权）：
	 * 订单服务校验完订单归属后转发过来，客户不直接调用本接口
	 *
	 * @return 新工单id
	 */
	@OperLog(module = "异常工单", type = OperationType.CREATE, content = "客户提交客诉工单")
	@PostMapping("/internal/from-customer")
	public Result<Long> createFromCustomer(@RequestBody @Validated CustomerWorkOrderDTO customerWorkOrderDTO) {
		Long id = workOrderService.createCustomerComplaint(customerWorkOrderDTO);
		return Result.success("提交成功", id);
	}
	
	/**
	 * 分配工单
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "分配工单")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/assign")
	public Result<Void> assign(@RequestBody @Validated AssignWorkOrderDTO assignWorkOrderDTO) {
		workOrderService.assign(assignWorkOrderDTO);
		return Result.success("分配成功");
	}
	
	/**
	 * 开始处理工单
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "开始处理工单")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/process")
	public Result<Void> process(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.process(handleWorkOrderDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 提交复核
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "提交工单复核")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/submit")
	public Result<Void> submit(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.submit(handleWorkOrderDTO);
		return Result.success("提交成功");
	}
	
	/**
	 * 复核工单（通过/驳回）
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "复核工单")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/review")
	public Result<Void> review(@RequestBody @Validated ReviewWorkOrderDTO reviewWorkOrderDTO) {
		workOrderService.review(reviewWorkOrderDTO);
		return Result.success("复核完成");
	}
	
	/**
	 * 关闭工单
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "关闭工单")
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.CUSTOMER_SERVICE, RoleCodes.WAREHOUSE_MANAGER, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/close")
	public Result<Void> close(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.close(handleWorkOrderDTO);
		return Result.success("关闭成功");
	}
	
	/**
	 * 我提交的客诉工单分页（客户端只读，客户同样是 sys_user 的账号，按 customer 角色准入）
	 */
	@SaCheckRole(value = RoleCodes.CUSTOMER, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/my")
	public Result<PageResult<WorkOrderVO>> getMyWorkOrderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                          @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                          @RequestParam(value = "status", required = false) Byte status) {
		PageResult<WorkOrderVO> result = workOrderService.getMyWorkOrderPage(number, limit, status, StpKit.SYS_USER.getLoginIdAsLong());
		return Result.success("查询成功", result);
	}
	
	/**
	 * 我提交的客诉工单详情（校验归属，防止越权看他人工单）
	 */
	@SaCheckRole(value = RoleCodes.CUSTOMER, type = StpKit.SYS_USER_TYPE)
	@GetMapping("/my/{id}")
	public Result<WorkOrderDetailsVO> getMyWorkOrderDetails(@PathVariable Long id) {
		WorkOrderDetailsVO details = workOrderService.getMyWorkOrderDetails(id, StpKit.SYS_USER.getLoginIdAsLong());
		return Result.success("查询成功", details);
	}
	
	/**
	 * 分页查询工单
	 */
	@GetMapping("/page")
	public Result<PageResult<WorkOrderVO>> getWorkOrderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                        @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                        QueryWorkOrderDTO condition) {
		PageResult<WorkOrderVO> result = workOrderService.getWorkOrderPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 工单统计（总量、状态分布、类型分布、平均处理时长）
	 */
	@GetMapping("/stats")
	public Result<WorkOrderStatsVO> getStats() {
		WorkOrderStatsVO stats = workOrderService.getStats();
		return Result.success("查询成功", stats);
	}
	
	/**
	 * 工单详情（含流转轨迹）
	 */
	@GetMapping("/{id}")
	public Result<WorkOrderDetailsVO> getWorkOrderDetails(@PathVariable Long id) {
		WorkOrderDetailsVO details = workOrderService.getWorkOrderDetails(id);
		return Result.success("查询成功", details);
	}
}
