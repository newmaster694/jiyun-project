package com.jiyun.admin.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.core.bean.BeanUtil;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.domain.enums.OperationType;
import com.jiyun.admin.domain.dto.QueryWorkRuleDTO;
import com.jiyun.admin.domain.dto.WorkRuleDTO;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.admin.service.IWorkRuleService;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
 * 异常工单规则管理接口（规则引擎条件配置）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/work/rule")
public class WorkRuleController {
	
	private final IWorkRuleService workRuleService;
	
	/**
	 * 添加规则
	 */
	@OperLog(module = "工单规则", type = OperationType.CREATE, content = "添加工单规则")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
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
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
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
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteRule(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		workRuleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用规则
	 */
	@OperLog(module = "工单规则", type = OperationType.UPDATE, content = "启用/停用工单规则")
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/enabled")
	public Result<Void> changeEnabled(@PathVariable Long id,
	                                  @RequestParam("enabled") @NotNull(message = "启用状态不能为空") Boolean enabled) {
		workRuleService.changeEnabled(id, enabled);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询规则
	 */
	@GetMapping("/page")
	public Result<PageResult<WorkRule>> getRulePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                QueryWorkRuleDTO condition) {
		PageResult<WorkRule> result = workRuleService.getRulePage(number, limit, condition);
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
