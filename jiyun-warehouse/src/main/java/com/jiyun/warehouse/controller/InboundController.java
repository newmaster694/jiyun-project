package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.warehouse.domain.dto.InboundMatchDTO;
import com.jiyun.warehouse.domain.dto.InboundReportDTO;
import com.jiyun.warehouse.domain.dto.QueryInboundDTO;
import com.jiyun.warehouse.domain.vo.InboundRecordVO;
import com.jiyun.warehouse.service.IInboundService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 入库智能质检接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/inbound")
public class InboundController {
	
	private final IInboundService wmsInboundService;
	
	/**
	 * 设备上报入库质检数据（IoT 桥接回调，MQTT warehouse/inbound → 云端落库）
	 *
	 * @return 新记录id
	 */
	@PostMapping("/report")
	public Result<Long> report(@RequestBody @Validated InboundReportDTO inboundReportDTO) {
		Long id = wmsInboundService.report(inboundReportDTO);
		return Result.success("上报成功", id);
	}
	
	/**
	 * 人工匹配入库记录到包裹/订单
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/match")
	public Result<Void> manualMatch(@PathVariable Long id, @RequestBody @Validated InboundMatchDTO inboundMatchDTO) {
		wmsInboundService.manualMatch(id, inboundMatchDTO);
		return Result.success("匹配成功");
	}
	
	/**
	 * 分页查询入库质检记录
	 */
	@GetMapping("/page")
	public Result<PageResult<InboundRecordVO>> getInboundPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                          @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                          QueryInboundDTO condition) {
		PageResult<InboundRecordVO> result = wmsInboundService.getInboundPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 入库质检记录详情
	 */
	@GetMapping("/{id}")
	public Result<InboundRecordVO> getInboundDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsInboundService.getInboundDetails(id));
	}
}
