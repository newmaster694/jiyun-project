package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.dto.LocationDTO;
import com.jiyun.warehouse.domain.dto.QueryLocationDTO;
import com.jiyun.warehouse.domain.entity.Location;
import com.jiyun.warehouse.service.ILocationService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

/**
 * 库位管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/location")
public class LocationController {
	
	private final ILocationService wmsLocationService;
	
	/**
	 * 添加库位
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createLocation(@RequestBody @Validated(RequestGroup.Insert.class) LocationDTO locationDTO) {
		wmsLocationService.createLocation(locationDTO);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新库位
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateLocation(@RequestBody @Validated(RequestGroup.Update.class) LocationDTO locationDTO) {
		wmsLocationService.updateLocation(locationDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除库位（库位上仍有库存时拒绝）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping("/{id}")
	public Result<Void> deleteLocation(@PathVariable Long id) {
		wmsLocationService.removeLocation(id);
		return Result.success("删除成功");
	}
	
	/**
	 * 变更库位状态（0空闲 1占用 2锁定 3禁用）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/status")
	public Result<Void> changeStatus(@PathVariable Long id,
	                                 @RequestParam("status") @NotNull(message = "状态不能为空") @Min(value = 0, message = "状态取值范围为0-3") @Max(value = 3, message = "状态取值范围为0-3") Byte status) {
		wmsLocationService.changeStatus(id, status);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询库位
	 */
	@GetMapping("/page")
	public Result<PageResult<Location>> getLocationPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                    @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                    QueryLocationDTO condition) {
		PageResult<Location> result = wmsLocationService.getLocationPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取库位详情
	 */
	@GetMapping("/{id}")
	public Result<Location> getLocationDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsLocationService.getById(id));
	}
}
