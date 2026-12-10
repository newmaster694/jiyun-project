package com.jiyun.iot.controller;

import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.iot.domain.dto.EnvReportDTO;
import com.jiyun.iot.domain.dto.QueryControlLogDTO;
import com.jiyun.iot.domain.dto.QueryEnvDataDTO;
import com.jiyun.iot.domain.entity.IotEnvControlLog;
import com.jiyun.iot.domain.entity.IotEnvData;
import com.jiyun.iot.service.IIotEnvControlService;
import com.jiyun.iot.service.IIotEnvDataService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 仓库环境监测接口（任务书 2.1：数据采集、实时监控、历史查询）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/env")
public class IotEnvDataController {
	
	private final IIotEnvDataService iotEnvDataService;
	
	private final IIotEnvControlService iotEnvControlService;
	
	/**
	 * 环境数据上报（设备回调，免登录；MQTT warehouse/env/{nodeId} 亦桥接至此）
	 *
	 * @return 新记录id
	 */
	@PostMapping("/report")
	public Result<Long> report(@RequestBody @Validated EnvReportDTO envReportDTO) {
		Long id = iotEnvDataService.report(envReportDTO);
		return Result.success("上报成功", id);
	}
	
	/**
	 * 各监测节点最新环境数据（实时大屏数据源）
	 */
	@GetMapping("/latest")
	public Result<List<IotEnvData>> getLatest(@RequestParam(value = "warehouseId", required = false) Long warehouseId) {
		return Result.success("查询成功", iotEnvDataService.getLatestByWarehouse(warehouseId));
	}
	
	/**
	 * 历史环境数据分页查询（按仓库/设备/时间段）
	 */
	@GetMapping("/page")
	public Result<PageResult<IotEnvData>> getEnvPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                 @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                 QueryEnvDataDTO condition) {
		PageResult<IotEnvData> result = iotEnvDataService.getEnvPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 环境联动控制日志分页查询
	 */
	@GetMapping("/control-log/page")
	public Result<PageResult<IotEnvControlLog>> getControlLogPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                              @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                              QueryControlLogDTO condition) {
		PageResult<IotEnvControlLog> result = iotEnvControlService.getLogPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
}
