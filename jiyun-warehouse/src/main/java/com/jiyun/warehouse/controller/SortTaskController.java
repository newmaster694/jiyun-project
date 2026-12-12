package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.warehouse.domain.dto.HandleSortTaskDTO;
import com.jiyun.warehouse.domain.dto.QuerySortTaskDTO;
import com.jiyun.warehouse.domain.dto.SortTaskCreateDTO;
import com.jiyun.warehouse.domain.vo.SortTaskVO;
import com.jiyun.warehouse.service.ISortTaskService;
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

/**
 * 分拣任务接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/sort/task")
public class SortTaskController {
	
	private final ISortTaskService wmsSortTaskService;
	
	/**
	 * 创建分拣任务
	 *
	 * @return 新任务id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createTask(@RequestBody @Validated SortTaskCreateDTO sortTaskCreateDTO) {
		Long id = wmsSortTaskService.createTask(sortTaskCreateDTO);
		return Result.success("创建成功", id);
	}
	
	/**
	 * 下发分拣指令到 STM32（排队中 → 已下发）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/issue")
	public Result<Void> issue(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.issue(handleSortTaskDTO);
		return Result.success("下发成功");
	}
	
	/**
	 * 设备回报开始执行（IoT 桥接回调）
	 */
	@PutMapping("/start")
	public Result<Void> start(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.start(handleSortTaskDTO);
		return Result.success("操作成功");
	}
	
	/**
	 * 设备回报分拣成功，红外确认落货（IoT 桥接回调）
	 */
	@PutMapping("/finish")
	public Result<Void> finish(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.finish(handleSortTaskDTO);
		return Result.success("分拣成功");
	}
	
	/**
	 * 设备回报卡货（IoT 桥接回调），触发人工介入流程
	 */
	@PutMapping("/jam")
	public Result<Void> jam(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.jam(handleSortTaskDTO);
		return Result.success("已记录卡货");
	}
	
	/**
	 * 人工介入闭环（卡货 → 人工介入），计入介入人绩效
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/intervene")
	public Result<Void> intervene(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.intervene(handleSortTaskDTO);
		return Result.success("人工介入完成");
	}
	
	/**
	 * 取消分拣任务
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/cancel")
	public Result<Void> cancel(@RequestBody @Validated HandleSortTaskDTO handleSortTaskDTO) {
		wmsSortTaskService.cancel(handleSortTaskDTO);
		return Result.success("取消成功");
	}
	
	/**
	 * 分页查询分拣任务（进度看板数据源）
	 */
	@GetMapping("/page")
	public Result<PageResult<SortTaskVO>> getTaskPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                  @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                  QuerySortTaskDTO condition) {
		PageResult<SortTaskVO> result = wmsSortTaskService.getTaskPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 分拣任务详情
	 */
	@GetMapping("/{id}")
	public Result<SortTaskVO> getTaskDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsSortTaskService.getTaskDetails(id));
	}
}
