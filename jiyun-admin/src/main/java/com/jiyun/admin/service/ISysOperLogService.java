package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.QueryOperLogDTO;
import com.jiyun.admin.domain.entity.SysOperLog;
import com.jiyun.common.model.PageResult;

public interface ISysOperLogService {
	
	/**
	 * 保存操作日志（异步落库，不阻塞业务请求）
	 */
	void saveLog(SysOperLog operLog);
	
	/**
	 * 分页查询操作日志
	 *
	 * @param number    页码
	 * @param limit     每页大小
	 * @param condition 查询条件
	 */
	PageResult<SysOperLog> getLogPage(Integer number, Integer limit, QueryOperLogDTO condition);
}
