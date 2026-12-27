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
	
	@Async("operLogExecutor") //这里使用配置好的线程池执行异步操作
	@Override
	public void saveLog(SysOperLog operLog) {
		sysOperLogMapper.insert(operLog);
	}
	
	@Override
	public PageResult<SysOperLog> getLogPage(QueryOperLogDTO condition) {
		LambdaQueryWrapper<SysOperLog> queryWrapper = new LambdaQueryWrapper<>();
		
		//构造查询条件（比较用户id、用户名、模块名、操作类型、状态、以及创建时间周期）
		queryWrapper
				.eq(
						condition.getUserId() != null,
						SysOperLog::getUserId,
						condition.getUserId())
				.like(
						StrUtil.isNotBlank(condition.getUsername()),
						SysOperLog::getUsername,
						condition.getUsername())
				.eq(
						StrUtil.isNotBlank(condition.getModule()),
						SysOperLog::getModule,
						condition.getModule())
				.eq(
						StrUtil.isNotBlank(condition.getOperType()),
						SysOperLog::getOperType,
						condition.getOperType())
				.eq(
						condition.getStatus() != null,
						SysOperLog::getStatus,
						condition.getStatus())
				.ge(
						condition.getBeginTime() != null,
						SysOperLog::getCreateTime,
						condition.getBeginTime())
				.le(
						condition.getEndTime() != null,
						SysOperLog::getCreateTime,
						condition.getEndTime())
				.orderByDesc(SysOperLog::getId);
		
		Page<SysOperLog> page = sysOperLogMapper.selectPage(new Page<>(condition.getNumber(), condition.getLimit()), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
}
