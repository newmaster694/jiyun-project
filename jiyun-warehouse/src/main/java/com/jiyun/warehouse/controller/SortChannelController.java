package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.dto.SortChannelDTO;
import com.jiyun.warehouse.domain.entity.SortChannel;
import com.jiyun.warehouse.service.ISortChannelService;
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
 * 分拣通道管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/sort/channel")
public class SortChannelController {
	
	private final ISortChannelService wmsSortChannelService;
	
	/**
	 * 添加分拣通道
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createChannel(@RequestBody @Validated(RequestGroup.Insert.class) SortChannelDTO sortChannelDTO) {
		wmsSortChannelService.createChannel(sortChannelDTO);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新分拣通道
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateChannel(@RequestBody @Validated(RequestGroup.Update.class) SortChannelDTO sortChannelDTO) {
		wmsSortChannelService.updateChannel(sortChannelDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除分拣通道
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteChannel(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		wmsSortChannelService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用通道
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/status")
	public Result<Void> changeStatus(@PathVariable Long id,
	                                 @RequestParam("status") @NotNull(message = "状态不能为空") @Min(value = 0, message = "状态只能为0或1") @Max(value = 1, message = "状态只能为0或1") Byte status) {
		wmsSortChannelService.changeStatus(id, status);
		return Result.success("操作成功");
	}
	
	/**
	 * 查询指定设备的全部分拣通道
	 */
	@GetMapping("/list")
	public Result<List<SortChannel>> listByDevice(@RequestParam("deviceId") @NotNull(message = "设备id不能为空") Long deviceId) {
		return Result.success("查询成功", wmsSortChannelService.listByDevice(deviceId));
	}
	
	/**
	 * 获取通道详情
	 */
	@GetMapping("/{id}")
	public Result<SortChannel> getChannelDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsSortChannelService.getById(id));
	}
}
