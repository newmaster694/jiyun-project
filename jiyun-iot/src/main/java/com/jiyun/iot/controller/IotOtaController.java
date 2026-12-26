package com.jiyun.iot.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.iot.domain.dto.OtaCreateDTO;
import com.jiyun.iot.domain.dto.OtaReportDTO;
import com.jiyun.iot.domain.dto.QueryOtaDTO;
import com.jiyun.iot.domain.entity.IotDeviceOta;
import com.jiyun.iot.service.iot.IotDeviceOtaService;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 设备 OTA 远程升级接口：远程下发指令
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RestController
@RequestMapping("/iot/ota")
public class IotOtaController {
	
	@Resource
	private IotDeviceOtaService iotDeviceOtaService;
	
	/**
	 * 创建升级任务（待下发）
	 *
	 * @return 新记录id
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Long> createOta(@RequestBody @Validated OtaCreateDTO otaCreateDTO) {
		Long id = iotDeviceOtaService.createOta(otaCreateDTO);
		return Result.success("创建成功", id);
	}
	
	/**
	 * 下发升级指令（MQTT ota/cmd/{deviceId}）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/issue")
	public Result<Void> issueOta(@PathVariable Long id) {
		iotDeviceOtaService.issueOta(id);
		return Result.success("下发成功");
	}
	
	/**
	 * 设备回报升级进度（设备回调，免登录）
	 */
	@PostMapping("/report")
	public Result<Void> report(@RequestBody @Validated OtaReportDTO otaReportDTO) {
		iotDeviceOtaService.report(otaReportDTO);
		return Result.success("回报已记录");
	}
	
	/**
	 * 分页查询升级记录
	 */
	@GetMapping("/page")
	public Result<PageResult<IotDeviceOta>> getOtaPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                   @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                   QueryOtaDTO condition) {
		PageResult<IotDeviceOta> result = iotDeviceOtaService.getOtaPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 升级记录详情
	 */
	@GetMapping("/{id}")
	public Result<IotDeviceOta> getOtaDetails(@PathVariable Long id) {
		return Result.success("查询成功", iotDeviceOtaService.getOtaDetails(id));
	}
}
