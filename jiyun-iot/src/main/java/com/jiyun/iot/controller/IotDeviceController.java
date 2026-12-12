package com.jiyun.iot.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.iot.domain.dto.DeviceDTO;
import com.jiyun.iot.domain.dto.DeviceHeartbeatDTO;
import com.jiyun.iot.domain.dto.QueryDeviceDTO;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.service.IIotDeviceService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * IoT 设备接入与管理接口（任务书 2.6-(2)：设备登记、信息查看、状态）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/device")
public class IotDeviceController {
	
	private final IIotDeviceService iotDeviceService;
	
	/**
	 * 登记设备
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createDevice(@RequestBody @Validated(RequestGroup.Insert.class) DeviceDTO deviceDTO) {
		iotDeviceService.createDevice(deviceDTO);
		return Result.success("登记成功");
	}
	
	/**
	 * 更新设备信息
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateDevice(@RequestBody @Validated(RequestGroup.Update.class) DeviceDTO deviceDTO) {
		iotDeviceService.updateDevice(deviceDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除设备
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteDevice(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		iotDeviceService.removeDevices(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 变更设备运行状态（1正常 2故障 3维护）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/run-status")
	public Result<Void> changeRunStatus(@PathVariable Long id,
	                                    @RequestParam("runStatus") @NotNull(message = "运行状态不能为空") @Min(value = 1, message = "运行状态取值范围为1-3") @Max(value = 3, message = "运行状态取值范围为1-3") Byte runStatus) {
		iotDeviceService.changeRunStatus(id, runStatus);
		return Result.success("操作成功");
	}
	
	/**
	 * 设备心跳上报（设备回调，免登录）
	 */
	@PostMapping("/heartbeat")
	public Result<Void> heartbeat(@RequestBody @Validated DeviceHeartbeatDTO deviceHeartbeatDTO) {
		iotDeviceService.heartbeat(deviceHeartbeatDTO);
		return Result.success("心跳已记录");
	}
	
	/**
	 * 分页查询设备（任务书 2.1-(4)：设备在线状态与最后在线时间）
	 */
	@GetMapping("/page")
	public Result<PageResult<IotDevice>> getDevicePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                   @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                   QueryDeviceDTO condition) {
		PageResult<IotDevice> result = iotDeviceService.getDevicePage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 设备详情
	 */
	@GetMapping("/{id}")
	public Result<IotDevice> getDeviceDetails(@PathVariable Long id) {
		return Result.success("查询成功", iotDeviceService.getDeviceDetails(id));
	}
	
	/**
	 * 设备所属仓库查询（服务间内部接口，Same-Token 鉴权）。
	 * warehouse 的入库记录、分拣任务只有 device_id，要靠它回填仓库归属才能被数据权限插件过滤。
	 */
	@GetMapping("/internal/{id}/warehouse")
	public Result<Long> getDeviceWarehouse(@PathVariable Long id) {
		return Result.success("查询成功", iotDeviceService.getDeviceWarehouseId(id));
	}
}
