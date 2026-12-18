package com.jiyun.logistics.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.core.bean.BeanUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.logistics.domain.dto.QueryRiderDTO;
import com.jiyun.logistics.domain.dto.RiderDTO;
import com.jiyun.logistics.domain.dto.RiderLocationDTO;
import com.jiyun.logistics.domain.entity.Rider;
import com.jiyun.logistics.domain.enums.RiderWorkStatus;
import com.jiyun.logistics.service.IRiderService;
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
 * 骑手/配送员管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/logistics/rider")
public class RiderController {
	
	private final IRiderService riderService;
	
	/**
	 * 添加骑手
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createRider(@RequestBody @Validated(RequestGroup.Insert.class) RiderDTO riderDTO) {
		Rider rider = BeanUtil.copyProperties(riderDTO, Rider.class, "workStatus");
		rider.setWorkStatus(riderDTO.workStatus() == null
				? RiderWorkStatus.FREE
				: RiderWorkStatus.of(riderDTO.workStatus()));
		rider.setDeleted(false);
		riderService.save(rider);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新骑手信息
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateRider(@RequestBody @Validated(RequestGroup.Update.class) RiderDTO riderDTO) {
		//workStatus 入参是数字码，Hutool 会按枚举 ordinal 转换，与 code 不等价，必须显式映射
		Rider rider = BeanUtil.copyProperties(riderDTO, Rider.class, "workStatus");
		rider.setWorkStatus(riderDTO.workStatus() == null ? null : RiderWorkStatus.of(riderDTO.workStatus()));
		riderService.updateById(rider);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除骑手
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteRider(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		riderService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 变更工作状态（0空闲 1配送中 2休息）
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/work-status")
	public Result<Void> changeWorkStatus(@PathVariable Long id,
	                                     @RequestParam("workStatus") @NotNull(message = "工作状态不能为空") @Min(value = 0, message = "工作状态取值范围为0-2") @Max(value = 2, message = "工作状态取值范围为0-2") Byte workStatus) {
		riderService.changeWorkStatus(id, workStatus);
		return Result.success("操作成功");
	}
	
	/**
	 * 骑手位置上报（模拟定位，地图实时展示）
	 */
	@PutMapping("/location")
	public Result<Void> updateLocation(@RequestBody @Validated RiderLocationDTO riderLocationDTO) {
		riderService.updateLocation(riderLocationDTO);
		return Result.success("位置已更新");
	}
	
	/**
	 * 分页查询骑手
	 */
	@GetMapping("/page")
	public Result<PageResult<Rider>> getRiderPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                              @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                              QueryRiderDTO condition) {
		PageResult<Rider> result = riderService.getRiderPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 骑手详情
	 */
	@GetMapping("/{id}")
	public Result<Rider> getRiderDetails(@PathVariable Long id) {
		return Result.success("查询成功", riderService.getById(id));
	}
}
