package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.admin.domain.dto.QueryOperLogDTO;
import com.jiyun.admin.domain.entity.SysOperLog;
import com.jiyun.admin.service.ISysOperLogService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志查询接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
@RestController
@RequestMapping("/sys/operlog")
public class SysOperLogController {
	
	private final ISysOperLogService sysOperLogService;
	
	/**
	 * 分页查询操作日志
	 */
	@GetMapping("/page")
	public Result<PageResult<SysOperLog>> getLogPage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                 @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                 QueryOperLogDTO condition) {
		PageResult<SysOperLog> result = sysOperLogService.getLogPage(number, limit, condition);
		return Result.success("查询成功", result);
	}
}
