package com.jiyun.admin.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.admin.domain.dto.QueryWorkRuleDTO;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.common.model.PageResult;

import java.util.List;
import java.util.Map;

public interface IWorkRuleService extends IService<WorkRule> {
	
	/**
	 * 分页查询工单规则
	 *
	 * @param number    页码
	 * @param limit     每页大小
	 * @param condition 查询条件
	 */
	PageResult<WorkRule> getRulePage(Integer number, Integer limit, QueryWorkRuleDTO condition);
	
	/**
	 * 启用/停用规则
	 *
	 * @param id      规则id
	 * @param enabled 是否启用
	 */
	void changeEnabled(Long id, Boolean enabled);
	
	/**
	 * 规则引擎：用业务事实数据求值所有启用规则的条件表达式，返回命中的规则列表
	 *
	 * @param facts 事实数据（如 temperature=45、weight_deviation=12）
	 */
	List<WorkRule> matchRules(Map<String, Object> facts);
}
