package com.jiyun.logistics.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.logistics.domain.dto.AssignRouteDTO;
import com.jiyun.logistics.domain.dto.QueryRoutePlanDTO;
import com.jiyun.logistics.domain.dto.ReorderStopsDTO;
import com.jiyun.logistics.domain.dto.RoutePlanCreateDTO;
import com.jiyun.logistics.domain.dto.StopActionDTO;
import com.jiyun.logistics.domain.vo.RoutePlanDetailsVO;
import com.jiyun.logistics.domain.vo.RoutePlanVO;
import com.jiyun.logistics.domain.vo.RouteStopVO;
import com.jiyun.logistics.service.IRoutePlanService;
import com.jiyun.logistics.service.IRouteStopService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 配送路线规划与派单调度接口（任务书 2.7）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/logistics/route")
public class RouteController {
	
	private final IRoutePlanService routePlanService;
	
	private final IRouteStopService routeStopService;
	
	/**
	 * 生成配送方案（VRP/TSP 路线优化）
	 *
	 * @return 新方案id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createPlan(@RequestBody @Validated RoutePlanCreateDTO routePlanCreateDTO) {
		Long id = routePlanService.createPlan(routePlanCreateDTO);
		return Result.success("规划成功", id);
	}
	
	/**
	 * 派单/人工改派骑手与车辆
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/assign")
	public Result<Void> assign(@RequestBody @Validated AssignRouteDTO assignRouteDTO) {
		routePlanService.assign(assignRouteDTO);
		return Result.success("派单成功");
	}
	
	/**
	 * 途经点人工重排（重算里程与ETA）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/reorder")
	public Result<Void> reorderStops(@RequestBody @Validated ReorderStopsDTO reorderStopsDTO) {
		routePlanService.reorderStops(reorderStopsDTO);
		return Result.success("重排成功");
	}
	
	/**
	 * 发车（方案 → 配送中，联动包裹出库/运输）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/start")
	public Result<Void> start(@PathVariable Long id) {
		routePlanService.start(id);
		return Result.success("发车成功");
	}
	
	/**
	 * 取消方案（仅未发车可取消）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/cancel")
	public Result<Void> cancel(@PathVariable Long id) {
		routePlanService.cancel(id);
		return Result.success("取消成功");
	}
	
	/**
	 * 分页查询配送方案
	 */
	@GetMapping("/page")
	public Result<PageResult<RoutePlanVO>> getPlanPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                   @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                   QueryRoutePlanDTO condition) {
		PageResult<RoutePlanVO> result = routePlanService.getPlanPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 方案详情（含途经点，前端地图动态连线数据源）
	 */
	@GetMapping("/{id}")
	public Result<RoutePlanDetailsVO> getPlanDetails(@PathVariable Long id) {
		return Result.success("查询成功", routePlanService.getPlanDetails(id));
	}
	
	/**
	 * 途经点列表（按配送顺序）
	 */
	@GetMapping("/{id}/stops")
	public Result<List<RouteStopVO>> listStops(@PathVariable Long id) {
		return Result.success("查询成功", routeStopService.listByPlan(id));
	}
	
	/**
	 * 骑手到达途经点
	 */
	@PutMapping("/stop/arrive")
	public Result<Void> arrive(@RequestBody @Validated StopActionDTO stopActionDTO) {
		routeStopService.arrive(stopActionDTO);
		return Result.success("已记录到达");
	}
	
	/**
	 * 妥投签收（联动包裹签收，全部终态后方案自动完成）
	 */
	@PutMapping("/stop/sign")
	public Result<Void> sign(@RequestBody @Validated StopActionDTO stopActionDTO) {
		routeStopService.sign(stopActionDTO);
		return Result.success("签收成功");
	}
	
	/**
	 * 途经点异常标记（拒收/联系不上等）
	 */
	@PutMapping("/stop/abnormal")
	public Result<Void> markAbnormal(@RequestBody @Validated StopActionDTO stopActionDTO) {
		routeStopService.markAbnormal(stopActionDTO);
		return Result.success("已记录异常");
	}
}
