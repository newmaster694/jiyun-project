package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.warehouse.domain.dto.PerformanceRecordDTO;
import com.jiyun.warehouse.domain.dto.QueryPerformanceDTO;
import com.jiyun.warehouse.domain.entity.Performance;
import com.jiyun.warehouse.domain.vo.PerformanceAlertVO;
import com.jiyun.warehouse.domain.vo.PerformanceRankVO;
import com.jiyun.warehouse.domain.vo.PerformanceTrendVO;
import com.jiyun.warehouse.service.IPerformanceService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 仓储作业绩效接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/performance")
public class PerformanceController {
	
	private final IPerformanceService wmsPerformanceService;
	
	/**
	 * 上报绩效活动增量（拣货/分拣/入库计数）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/record")
	public Result<Void> recordActivity(@RequestBody @Validated PerformanceRecordDTO performanceRecordDTO) {
		wmsPerformanceService.recordActivity(performanceRecordDTO);
		return Result.success("上报成功");
	}
	
	/**
	 * 将某天小时数据汇总为全天数据（可由定时任务调用）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping("/rollup")
	public Result<Void> rollup(@RequestParam(value = "date", required = false)
	                           @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
		wmsPerformanceService.rollup(date);
		return Result.success("汇总成功");
	}
	
	/**
	 * 分页查询绩效明细
	 */
	@GetMapping("/page")
	public Result<PageResult<Performance>> getPerformancePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                          @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                          QueryPerformanceDTO condition) {
		PageResult<Performance> result = wmsPerformanceService.getPerformancePage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 绩效排行榜（默认当天前10名）
	 */
	@GetMapping("/ranking")
	public Result<List<PerformanceRankVO>> getRanking(@RequestParam(value = "date", required = false)
	                                                  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
	                                                  @RequestParam(value = "limit", required = false) Integer limit) {
		return Result.success("查询成功", wmsPerformanceService.getRanking(date, limit));
	}
	
	/**
	 * 个人绩效趋势（默认近30天，按天汇总）
	 */
	@GetMapping("/trend")
	public Result<List<PerformanceTrendVO>> getTrend(@RequestParam("userId") @NotNull(message = "用户id不能为空") Long userId,
	                                                 @RequestParam(value = "beginDate", required = false)
	                                                 @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate beginDate,
	                                                 @RequestParam(value = "endDate", required = false)
	                                                 @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
		return Result.success("查询成功", wmsPerformanceService.getTrend(userId, beginDate, endDate));
	}
	
	/**
	 * 绩效预警列表（低于预警线的指标，管理员介入依据）
	 */
	@GetMapping("/alerts")
	public Result<List<PerformanceAlertVO>> getAlerts(@RequestParam(value = "date", required = false)
	                                                  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
		return Result.success("查询成功", wmsPerformanceService.getAlerts(date));
	}
}
