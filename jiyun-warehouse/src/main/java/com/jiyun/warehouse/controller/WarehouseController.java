package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.core.bean.BeanUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.dto.QueryWarehouseDTO;
import com.jiyun.warehouse.domain.dto.WarehouseDTO;
import com.jiyun.warehouse.domain.entity.Warehouse;
import com.jiyun.warehouse.service.IWarehouseService;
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
 * 仓库管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/warehouse")
public class WarehouseController {
	
	private final IWarehouseService wmsWarehouseService;
	
	/**
	 * 添加仓库
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createWarehouse(@RequestBody @Validated(RequestGroup.Insert.class) WarehouseDTO warehouseDTO) {
		Warehouse warehouse = BeanUtil.copyProperties(warehouseDTO, Warehouse.class);
		warehouse.setStatus(warehouseDTO.status() == null ? (byte) 1 : warehouseDTO.status());
		warehouse.setDeleted(false);
		wmsWarehouseService.save(warehouse);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新仓库
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateWarehouse(@RequestBody @Validated(RequestGroup.Update.class) WarehouseDTO warehouseDTO) {
		Warehouse warehouse = BeanUtil.copyProperties(warehouseDTO, Warehouse.class);
		wmsWarehouseService.updateById(warehouse);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除仓库
	 *
	 * @return 被解除所属仓库的员工数
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Integer> deleteWarehouse(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		int unbound = wmsWarehouseService.removeWarehouses(ids);
		return Result.success(unbound > 0 ? "删除成功，已解除 " + unbound + " 人的所属仓库" : "删除成功", unbound);
	}
	
	/**
	 * 启用/停用仓库
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/status")
	public Result<Void> changeStatus(@PathVariable Long id,
	                                 @RequestParam("status") @NotNull(message = "状态不能为空") @Min(value = 0, message = "状态只能为0或1") @Max(value = 1, message = "状态只能为0或1") Byte status) {
		wmsWarehouseService.changeStatus(id, status);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询仓库
	 */
	@GetMapping("/page")
	public Result<PageResult<Warehouse>> getWarehousePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                      @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                      QueryWarehouseDTO condition) {
		PageResult<Warehouse> result = wmsWarehouseService.getWarehousePage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 查询所有启用中的仓库
	 */
	@GetMapping("/list")
	public Result<List<Warehouse>> getEnabledList() {
		return Result.success("查询成功", wmsWarehouseService.getEnabledList());
	}
	
	/**
	 * 获取仓库详情
	 */
	@GetMapping("/{id}")
	public Result<Warehouse> getWarehouseDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsWarehouseService.getById(id));
	}
}
