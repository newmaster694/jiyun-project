package com.jiyun.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.admin.dao.SysOperLogMapper;
import com.jiyun.admin.domain.dto.QueryOperLogDTO;
import com.jiyun.admin.domain.entity.SysOperLog;
import com.jiyun.common.model.PageResult;
import jakarta.annotation.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class SysOperLogServiceImpl implements SysOperLogService {
	
	@Resource
	private SysOperLogMapper sysOperLogMapper;
	
	@Async("operLogExecutor")//这里使用配置好的线程池执行异步操作
	@Override
	public void saveLog(SysOperLog operLog) {
		sysOperLogMapper.insert(operLog);
	}
	
	@Override
	public PageResult<SysOperLog> getLogPage(Integer number, Integer limit, QueryOperLogDTO condition) {
		LambdaQueryWrapper<SysOperLog> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.userId() != null, SysOperLog::getUserId, condition.userId())
				.like(StrUtil.isNotBlank(condition.username()), SysOperLog::getUsername, condition.username())
				.eq(StrUtil.isNotBlank(condition.module()), SysOperLog::getModule, condition.module())
				.eq(StrUtil.isNotBlank(condition.operType()), SysOperLog::getOperType, condition.operType())
				.eq(condition.status() != null, SysOperLog::getStatus, condition.status())
				.ge(condition.beginTime() != null, SysOperLog::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, SysOperLog::getCreateTime, condition.endTime())
				.orderByDesc(SysOperLog::getId);
		
		Page<SysOperLog> page = sysOperLogMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
