package com.jiyun.iot.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.iot.domain.dto.AlarmHandleDTO;
import com.jiyun.iot.domain.dto.QueryAlarmRecordDTO;
import com.jiyun.iot.domain.vo.AlarmRecordVO;
import com.jiyun.iot.service.IAlarmService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 告警记录接口（任务书 2.6-(3)：告警产生与处理）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/alarm")
public class AlarmRecordController {
	
	private final IAlarmService alarmService;
	
	/**
	 * 告警处理流转（处理中/已处理/已忽略）
	 */
	@SaCheckRole(value = {RoleCodes.ADMIN, RoleCodes.DEVICE_OPS, RoleCodes.WAREHOUSE_MANAGER}, mode = SaMode.OR, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/handle")
	public Result<Void> handle(@RequestBody @Validated AlarmHandleDTO alarmHandleDTO) {
		alarmService.handle(alarmHandleDTO);
		return Result.success("处理成功");
	}
	
	/**
	 * 分页查询告警记录
	 */
	@GetMapping("/page")
	public Result<PageResult<AlarmRecordVO>> getAlarmPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                      @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                      QueryAlarmRecordDTO condition) {
		PageResult<AlarmRecordVO> result = alarmService.getAlarmPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 告警详情
	 */
	@GetMapping("/{id}")
	public Result<AlarmRecordVO> getAlarmDetails(@PathVariable Long id) {
		return Result.success("查询成功", alarmService.getAlarmDetails(id));
	}
}
