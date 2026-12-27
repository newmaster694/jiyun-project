package com.jiyun.admin.controller;

import com.jiyun.admin.domain.dto.QueryOperLogDTO;
import com.jiyun.admin.domain.entity.SysOperLog;
import com.jiyun.admin.service.SysOperLogService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import jakarta.annotation.Resource;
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
@RestController
@RequestMapping("/sys/operlog")
public class SysOperLogController {
	
	@Resource
	private SysOperLogService sysOperLogService;
	
	/**
	 * 分页查询操作日志
	 */
	@GetMapping("/page")
	public Result<PageResult<SysOperLog>> getLogPage(@Validated QueryOperLogDTO condition) {
		PageResult<SysOperLog> result = sysOperLogService.getLogPage(condition);
		return Result.success("查询成功", result);
	}
}
