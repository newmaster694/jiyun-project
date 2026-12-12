package com.jiyun.logistics.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.core.bean.BeanUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.logistics.domain.dto.QueryVehicleDTO;
import com.jiyun.logistics.domain.dto.VehicleDTO;
import com.jiyun.logistics.domain.entity.Vehicle;
import com.jiyun.logistics.service.IVehicleService;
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
 * 配送车辆管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/logistics/vehicle")
public class VehicleController {
	
	private final IVehicleService vehicleService;
	
	/**
	 * 添加车辆
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createVehicle(@RequestBody @Validated(RequestGroup.Insert.class) VehicleDTO vehicleDTO) {
		Vehicle vehicle = BeanUtil.copyProperties(vehicleDTO, Vehicle.class);
		vehicle.setVehicleType(vehicleDTO.vehicleType() == null ? (byte) 1 : vehicleDTO.vehicleType());
		vehicle.setStatus(vehicleDTO.status() == null ? (byte) 1 : vehicleDTO.status());
		vehicle.setDeleted(false);
		vehicleService.save(vehicle);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新车辆
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateVehicle(@RequestBody @Validated(RequestGroup.Update.class) VehicleDTO vehicleDTO) {
		Vehicle vehicle = BeanUtil.copyProperties(vehicleDTO, Vehicle.class);
		vehicleService.updateById(vehicle);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除车辆
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteVehicle(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		vehicleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用车辆
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/status")
	public Result<Void> changeStatus(@PathVariable Long id,
	                                 @RequestParam("status") @NotNull(message = "状态不能为空") @Min(value = 0, message = "状态只能为0或1") @Max(value = 1, message = "状态只能为0或1") Byte status) {
		vehicleService.changeStatus(id, status);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询车辆
	 */
	@GetMapping("/page")
	public Result<PageResult<Vehicle>> getVehiclePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                  @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                  QueryVehicleDTO condition) {
		PageResult<Vehicle> result = vehicleService.getVehiclePage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 车辆详情
	 */
	@GetMapping("/{id}")
	public Result<Vehicle> getVehicleDetails(@PathVariable Long id) {
		return Result.success("查询成功", vehicleService.getById(id));
	}
}
