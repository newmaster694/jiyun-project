package com.jiyun.admin.controller;

import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.dto.*;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.vo.WorkOrderDetailsVO;
import com.jiyun.admin.domain.vo.WorkOrderStatsVO;
import com.jiyun.admin.domain.vo.WorkOrderVO;
import com.jiyun.admin.service.WorkOrderService;
import com.jiyun.admin.service.WorkOrderTriggerService;
import com.jiyun.common.model.CommonQueryPage;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.security.UserContext;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 物流异常工单接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RestController
@RequestMapping("/work/order")
public class WorkOrderController {
	
	@Resource
	private WorkOrderService workOrderService;
	
	@Resource
	private WorkOrderTriggerService workOrderTriggerService;
	
	/**
	 * 手动创建工单
	 *
	 * @return 新工单id
	 */
	@OperLog(module = "异常工单", type = OperationType.CREATE, content = "手动创建工单")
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
	@PutMapping("/assign")
	public Result<Void> assign(@RequestBody @Validated AssignWorkOrderDTO assignWorkOrderDTO) {
		workOrderService.assign(assignWorkOrderDTO);
		return Result.success("分配成功");
	}
	
	/**
	 * 开始处理工单
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "开始处理工单")
	@PutMapping("/process")
	public Result<Void> process(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.process(handleWorkOrderDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 提交复核
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "提交工单复核")
	@PutMapping("/submit")
	public Result<Void> submit(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.submit(handleWorkOrderDTO);
		return Result.success("提交成功");
	}
	
	/**
	 * 复核工单（通过/驳回）
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "复核工单")
	@PutMapping("/review")
	public Result<Void> review(@RequestBody @Validated ReviewWorkOrderDTO reviewWorkOrderDTO) {
		workOrderService.review(reviewWorkOrderDTO);
		return Result.success("复核完成");
	}
	
	/**
	 * 关闭工单
	 */
	@OperLog(module = "异常工单", type = OperationType.UPDATE, content = "关闭工单")
	@PutMapping("/close")
	public Result<Void> close(@RequestBody @Validated HandleWorkOrderDTO handleWorkOrderDTO) {
		workOrderService.close(handleWorkOrderDTO);
		return Result.success("关闭成功");
	}
	
	/**
	 * 我提交的客诉工单分页（客户端只读，客户同样是 sys_user 的账号，按 customer 角色准入）
	 */
	@GetMapping("/my")
	public Result<PageResult<WorkOrderVO>> getMyWorkOrderPage(@Validated CommonQueryPage queryPage,
	                                                          @RequestParam(value = "status", required = false) Byte status) {
		PageResult<WorkOrderVO> result = workOrderService.getMyWorkOrderPage(
				queryPage.getNumber(),
				queryPage.getLimit(),
				status,
				UserContext.currentUserId());
		return Result.success("查询成功", result);
	}
	
	/**
	 * 我提交的客诉工单详情
	 */
	@GetMapping("/my/{id}")
	public Result<WorkOrderDetailsVO> getMyWorkOrderDetails(@PathVariable Long id) {
		WorkOrderDetailsVO details = workOrderService.getMyWorkOrderDetails(id, StpKit.SYS_USER.getLoginIdAsLong());
		return Result.success("查询成功", details);
	}
	
	/**
	 * 分页查询工单
	 */
	@GetMapping("/page")
	public Result<PageResult<WorkOrderVO>> getWorkOrderPage(@Validated QueryWorkOrderDTO condition) {
		PageResult<WorkOrderVO> result = workOrderService.getWorkOrderPage(condition);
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
