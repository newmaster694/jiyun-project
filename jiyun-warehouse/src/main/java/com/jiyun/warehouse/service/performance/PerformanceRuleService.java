package com.jiyun.warehouse.service.performance;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.warehouse.domain.dto.PerformanceRuleDTO;
import com.jiyun.warehouse.domain.entity.PerformanceRule;

import java.util.List;

public interface PerformanceRuleService extends IService<PerformanceRule> {
	
	/**
	 * 新增绩效阈值规则（校验指标合法且唯一）
	 */
	void createRule(PerformanceRuleDTO performanceRuleDTO);
	
	/**
	 * 更新绩效阈值规则
	 */
	void updateRule(PerformanceRuleDTO performanceRuleDTO);
	
	/**
	 * 启用/停用规则
	 */
	void changeEnabled(Long id, Boolean enabled);
	
	/**
	 * 查询全部规则
	 */
	List<PerformanceRule> listRules();
}
