package com.jiyun.iot.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.iot.dao.AlarmRuleMapper;
import com.jiyun.iot.domain.dto.QueryAlarmRuleDTO;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.service.IAlarmRuleService;
import org.springframework.stereotype.Service;

@Service
public class AlarmRuleServiceImpl extends ServiceImpl<AlarmRuleMapper, AlarmRule> implements IAlarmRuleService {
	
	@Override
	public PageResult<AlarmRule> getRulePage(Integer number, Integer limit, QueryAlarmRuleDTO condition) {
		LambdaQueryWrapper<AlarmRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.ruleName()), AlarmRule::getRuleName, condition.ruleName())
				.eq(condition.sourceType() != null, AlarmRule::getSourceType, condition.sourceType())
				.eq(condition.alarmLevel() != null, AlarmRule::getAlarmLevel, condition.alarmLevel())
				.eq(condition.enabled() != null, AlarmRule::getEnabled, condition.enabled())
				.orderByDesc(AlarmRule::getId);
		
		Page<AlarmRule> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeEnabled(Long id, Boolean enabled) {
		AlarmRule rule = this.getById(id);
		if (rule == null) {
			throw new ServiceException("告警规则不存在或者已被删除");
		}
		
		rule.setEnabled(enabled);
		this.updateById(rule);
	}
}
