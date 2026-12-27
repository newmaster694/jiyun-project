package com.jiyun.admin.controller;

import cn.hutool.core.bean.BeanUtil;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.dto.QueryWorkRuleDTO;
import com.jiyun.admin.domain.dto.WorkRuleDTO;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.service.WorkRuleService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.validation.RequestGroup;
import jakarta.annotation.Resource;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 异常工单规则管理接口（规则引擎条件配置）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RestController
@RequestMapping("/work/rule")
public class WorkRuleController {
	
	@Resource
	private WorkRuleService workRuleService;
	
	/**
	 * 添加规则
	 */
	@OperLog(module = "工单规则", type = OperationType.CREATE, content = "添加工单规则")
	@PostMapping
	public Result<Void> createRule(@RequestBody @Validated(RequestGroup.Insert.class) WorkRuleDTO workRuleDTO) {
		WorkRule rule = BeanUtil.copyProperties(workRuleDTO, WorkRule.class);
		rule.setIsDelete(false);
		workRuleService.save(rule);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新规则
	 */
	@OperLog(module = "工单规则", type = OperationType.UPDATE, content = "更新工单规则")
	@PutMapping
	public Result<Void> updateRule(@RequestBody @Validated(RequestGroup.Update.class) WorkRuleDTO workRuleDTO) {
		WorkRule rule = BeanUtil.copyProperties(workRuleDTO, WorkRule.class);
		workRuleService.updateById(rule);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除规则
	 */
	@OperLog(module = "工单规则", type = OperationType.DELETE, content = "删除工单规则")
	@DeleteMapping
	public Result<Void> deleteRule(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		workRuleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用规则
	 */
	@OperLog(module = "工单规则", type = OperationType.UPDATE, content = "启用/停用工单规则")
	@PutMapping("/{id}/enabled")
	public Result<Void> changeEnabled(
			@PathVariable Long id,
			@RequestParam("enabled") @NotNull(message = "启用状态不能为空") Boolean enabled) {
		workRuleService.changeEnabled(id, enabled);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询规则
	 */
	@GetMapping("/page")
	public Result<PageResult<WorkRule>> getRulePage(@Validated QueryWorkRuleDTO condition) {
		PageResult<WorkRule> result = workRuleService.getRulePage(condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 获取规则详情
	 */
	@GetMapping("/{id}")
	public Result<WorkRule> getRuleDetails(@PathVariable Long id) {
		WorkRule rule = workRuleService.getById(id);
		return Result.success("查询成功", rule);
	}
}
