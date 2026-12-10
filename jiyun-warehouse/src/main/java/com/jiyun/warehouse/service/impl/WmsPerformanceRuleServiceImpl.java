package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.warehouse.dao.WmsPerformanceRuleMapper;
import com.jiyun.warehouse.domain.dto.PerformanceRuleDTO;
import com.jiyun.warehouse.domain.entity.WmsPerformanceRule;
import com.jiyun.warehouse.service.IWmsPerformanceRuleService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WmsPerformanceRuleServiceImpl extends ServiceImpl<WmsPerformanceRuleMapper, WmsPerformanceRule> implements IWmsPerformanceRuleService {
	
	@Override
	public void createRule(PerformanceRuleDTO performanceRuleDTO) {
		checkMetric(performanceRuleDTO.metric(), null);
		
		WmsPerformanceRule rule = BeanUtil.copyProperties(performanceRuleDTO, WmsPerformanceRule.class);
		rule.setEnabled(performanceRuleDTO.enabled() == null || performanceRuleDTO.enabled());
		
		this.save(rule);
	}
	
	@Override
	public void updateRule(PerformanceRuleDTO performanceRuleDTO) {
		WmsPerformanceRule existing = this.getById(performanceRuleDTO.id());
		if (existing == null) {
			throw new ServiceException("绩效规则不存在或者已被删除");
		}
		checkMetric(performanceRuleDTO.metric(), existing.getId());
		
		WmsPerformanceRule rule = BeanUtil.copyProperties(performanceRuleDTO, WmsPerformanceRule.class);
		this.updateById(rule);
	}
	
	@Override
	public void changeEnabled(Long id, Boolean enabled) {
		WmsPerformanceRule rule = this.getById(id);
		if (rule == null) {
			throw new ServiceException("绩效规则不存在或者已被删除");
		}
		
		rule.setEnabled(enabled);
		this.updateById(rule);
	}
	
	@Override
	public List<WmsPerformanceRule> listRules() {
		LambdaQueryWrapper<WmsPerformanceRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.orderByAsc(WmsPerformanceRule::getId);
		return this.list(queryWrapper);
	}
	
	/**
	 * 校验指标合法且唯一（表上有 uk_metric 唯一键，提前拦截给出友好提示）
	 */
	private void checkMetric(String metric, Long excludeId) {
		if (!WmsPerformanceServiceImpl.ALLOWED_METRICS.contains(metric)) {
			throw new ServiceException("不支持的绩效指标：" + metric + "，可选值：" + WmsPerformanceServiceImpl.ALLOWED_METRICS);
		}
		
		LambdaQueryWrapper<WmsPerformanceRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WmsPerformanceRule::getMetric, metric)
				.ne(excludeId != null, WmsPerformanceRule::getId, excludeId);
		if (this.count(queryWrapper) > 0) {
			throw new ServiceException("指标 " + metric + " 的规则已存在");
		}
	}
}
