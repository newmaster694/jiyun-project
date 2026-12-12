package com.jiyun.warehouse.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.warehouse.domain.dto.PerformanceRuleDTO;
import com.jiyun.warehouse.domain.entity.PerformanceRule;
import com.jiyun.warehouse.service.IPerformanceRuleService;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 绩效阈值规则管理接口
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/wms/performance/rule")
public class PerformanceRuleController {
	
	private final IPerformanceRuleService wmsPerformanceRuleService;
	
	/**
	 * 添加绩效规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createRule(@RequestBody @Validated(RequestGroup.Insert.class) PerformanceRuleDTO performanceRuleDTO) {
		wmsPerformanceRuleService.createRule(performanceRuleDTO);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新绩效规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateRule(@RequestBody @Validated(RequestGroup.Update.class) PerformanceRuleDTO performanceRuleDTO) {
		wmsPerformanceRuleService.updateRule(performanceRuleDTO);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除绩效规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteRule(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		wmsPerformanceRuleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/enabled")
	public Result<Void> changeEnabled(@PathVariable Long id,
	                                  @RequestParam("enabled") @NotNull(message = "启用状态不能为空") Boolean enabled) {
		wmsPerformanceRuleService.changeEnabled(id, enabled);
		return Result.success("操作成功");
	}
	
	/**
	 * 查询全部规则
	 */
	@GetMapping("/list")
	public Result<List<PerformanceRule>> listRules() {
		return Result.success("查询成功", wmsPerformanceRuleService.listRules());
	}
	
	/**
	 * 获取规则详情
	 */
	@GetMapping("/{id}")
	public Result<PerformanceRule> getRuleDetails(@PathVariable Long id) {
		return Result.success("查询成功", wmsPerformanceRuleService.getById(id));
	}
}
