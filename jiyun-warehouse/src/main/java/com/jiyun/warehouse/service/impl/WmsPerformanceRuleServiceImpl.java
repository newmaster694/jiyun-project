package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.warehouse.dao.WmsPerformanceRuleMapper;
import com.jiyun.warehouse.domain.dto.PerformanceRuleDTO;
import com.jiyun.warehouse.domain.entity.PerformanceRule;
import com.jiyun.warehouse.service.IWmsPerformanceRuleService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsPerformanceRuleServiceImpl extends ServiceImpl<WmsPerformanceRuleMapper, PerformanceRule> implements IWmsPerformanceRuleService {
	
	@Override
	public void createRule(PerformanceRuleDTO performanceRuleDTO) {
		checkMetric(performanceRuleDTO.metric(), null);
		
		PerformanceRule rule = BeanUtil.copyProperties(performanceRuleDTO, PerformanceRule.class);
		rule.setEnabled(performanceRuleDTO.enabled() == null || performanceRuleDTO.enabled());
		
		this.save(rule);
	}
	
	@Override
	public void updateRule(PerformanceRuleDTO performanceRuleDTO) {
		PerformanceRule existing = this.getById(performanceRuleDTO.id());
		if (existing == null) {
			throw new ServiceException("绩效规则不存在或者已被删除");
		}
		checkMetric(performanceRuleDTO.metric(), existing.getId());
		
		PerformanceRule rule = BeanUtil.copyProperties(performanceRuleDTO, PerformanceRule.class);
		this.updateById(rule);
	}
	
	@Override
	public void changeEnabled(Long id, Boolean enabled) {
		PerformanceRule rule = this.getById(id);
		if (rule == null) {
			throw new ServiceException("绩效规则不存在或者已被删除");
		}
		
		rule.setEnabled(enabled);
		this.updateById(rule);
	}
	
	@Override
	public List<PerformanceRule> listRules() {
		LambdaQueryWrapper<PerformanceRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.orderByAsc(PerformanceRule::getId);
		return this.list(queryWrapper);
	}
	
	/**
	 * 校验指标合法且唯一（表上有 uk_metric 唯一键，提前拦截给出友好提示）
	 */
	private void checkMetric(String metric, Long excludeId) {
		if (!WmsPerformanceServiceImpl.ALLOWED_METRICS.contains(metric)) {
			throw new ServiceException("不支持的绩效指标：" + metric + "，可选值：" + WmsPerformanceServiceImpl.ALLOWED_METRICS);
		}
		
		LambdaQueryWrapper<PerformanceRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(PerformanceRule::getMetric, metric)
				.ne(excludeId != null, PerformanceRule::getId, excludeId);
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("指标 " + metric + " 的规则已存在");
		}
	}
}
