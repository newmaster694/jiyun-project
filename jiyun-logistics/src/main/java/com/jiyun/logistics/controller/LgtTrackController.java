package com.jiyun.logistics.controller;

import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.logistics.domain.dto.QueryTrackDTO;
import com.jiyun.logistics.domain.dto.TrackReportDTO;
import com.jiyun.logistics.domain.entity.LgtTrack;
import com.jiyun.logistics.service.ITrackService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 物流轨迹接口（任务书 2.5：轨迹记录与查询）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/logistics/track")
public class LgtTrackController {
	
	private final ITrackService trackService;
	
	/**
	 * 内部接口：轨迹节点上报（order 服务在包裹状态推进处统一调用）
	 *
	 * @return 新轨迹id
	 */
	@PostMapping("/internal/report")
	public Result<Long> report(@RequestBody @Validated TrackReportDTO trackReportDTO) {
		Long id = trackService.report(trackReportDTO);
		return Result.success("上报成功", id);
	}
	
	/**
	 * 按包裹查询完整轨迹（按时间升序）
	 */
	@GetMapping("/parcel/{parcelId}")
	public Result<List<LgtTrack>> listByParcel(@PathVariable Long parcelId) {
		return Result.success("查询成功", trackService.listByParcel(parcelId));
	}
	
	/**
	 * 按订单查询全部包裹轨迹
	 */
	@GetMapping("/order/{orderId}")
	public Result<List<LgtTrack>> listByOrder(@PathVariable Long orderId) {
		return Result.success("查询成功", trackService.listByOrder(orderId));
	}
	
	/**
	 * 分页查询轨迹
	 */
	@GetMapping("/page")
	public Result<PageResult<LgtTrack>> getTrackPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                 @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                 QueryTrackDTO condition) {
		PageResult<LgtTrack> result = trackService.getTrackPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
}
