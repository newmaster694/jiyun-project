package com.jiyun.iot.controller;

import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.iot.domain.entity.AlarmNotify;
import com.jiyun.iot.service.IAlarmNotifyService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 告警通知接口（任务书 2.6-(4)：站内信查看与已读管理）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/alarm/notify")
public class AlarmNotifyController {
	
	private final IAlarmNotifyService alarmNotifyService;
	
	/**
	 * 我的站内信分页（含广播消息）
	 */
	@GetMapping("/my/page")
	public Result<PageResult<AlarmNotify>> getMyNotifyPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                       @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                       @RequestParam(value = "readFlag", required = false) Byte readFlag) {
		PageResult<AlarmNotify> result = alarmNotifyService.getMyNotifyPage(number, limit, readFlag);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 站内信标记已读
	 */
	@PutMapping("/{id}/read")
	public Result<Void> markRead(@PathVariable Long id) {
		alarmNotifyService.markRead(id);
		return Result.success("操作成功");
	}
	
	/**
	 * 我的站内信全部标记已读
	 */
	@PutMapping("/read-all")
	public Result<Void> markAllRead() {
		alarmNotifyService.markAllRead();
		return Result.success("操作成功");
	}
}
