package com.jiyun.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jiyun.admin.dao.WorkRuleMapper;
import com.jiyun.admin.domain.dto.QueryWorkRuleDTO;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.expression.MapAccessor;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class WorkRuleServiceImpl extends ServiceImpl<WorkRuleMapper, WorkRule> implements WorkRuleService {
	
	/**
	 * SpEL 解析器线程安全，可复用
	 */
	private static final SpelExpressionParser PARSER = new SpelExpressionParser();
	
	@Override
	public PageResult<WorkRule> getRulePage(QueryWorkRuleDTO condition) {
		LambdaQueryWrapper<WorkRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(
						StrUtil.isNotBlank(condition.getRuleName()),
						WorkRule::getRuleName,
						condition.getRuleName())
				.eq(
						condition.getWoType() != null,
						WorkRule::getWoType,
						condition.getWoType())
				.eq(
						condition.getEnabled() != null,
						WorkRule::getEnabled,
						condition.getEnabled())
				.orderByDesc(WorkRule::getId);
		
		Integer number = condition.getNumber();
		Integer limit = condition.getLimit();
		Page<WorkRule> page = this.page(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(page.getRecords(), page.getTotal());
	}
	
	@Override
	public void changeEnabled(Long id, Boolean enabled) {
		WorkRule rule = this.getById(id);
		if (rule == null) {
			throw new ServiceException("规则不存在或者已被删除");
		}
		
		rule.setEnabled(enabled);
		this.updateById(rule);
	}
	
	@Override
	public List<WorkRule> matchRules(Map<String, Object> facts) {
		LambdaQueryWrapper<WorkRule> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(WorkRule::getEnabled, true);
		
		List<WorkRule> matched = new ArrayList<>();
		for (WorkRule rule : this.list(queryWrapper)) {
			if (evaluate(rule.getConditionExpr(), facts)) {
				matched.add(rule);
			}
		}
		return matched;
	}
	
	/**
	 * 求值条件表达式（如 weight_deviation>10 && temperature>40），
	 * 使用受限的 SimpleEvaluationContext，只允许读取事实数据，防止表达式注入执行任意代码
	 */
	private boolean evaluate(String conditionExpr, Map<String, Object> facts) {
		try {
			SimpleEvaluationContext context = SimpleEvaluationContext
					.forPropertyAccessors(new MapAccessor())
					.withRootObject(facts)
					.build();
			
			Boolean result = PARSER.parseExpression(conditionExpr).getValue(context, Boolean.class);
			return Boolean.TRUE.equals(result);
		} catch (Exception e) {
			log.warn("规则表达式求值失败，表达式：{}，事实数据：{}", conditionExpr, facts, e);
			return false;
		}
	}
}
