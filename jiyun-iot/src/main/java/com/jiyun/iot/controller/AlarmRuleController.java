package com.jiyun.iot.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.jiyun.common.security.RoleCodes;
import cn.hutool.core.bean.BeanUtil;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.validation.RequestGroup;
import com.jiyun.iot.domain.dto.AlarmRuleDTO;
import com.jiyun.iot.domain.dto.QueryAlarmRuleDTO;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.domain.enums.AlarmLevel;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.service.IAlarmRuleService;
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
 * 告警参数配置接口（任务书 2.6-(3)：阈值设置、增删改查、启停）
 *
 * @author newmaster
 * @version 1.0.0
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/iot/alarm/rule")
public class AlarmRuleController {
	
	private final IAlarmRuleService alarmRuleService;
	
	/**
	 * 添加告警规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PostMapping
	public Result<Void> createRule(@RequestBody @Validated(RequestGroup.Insert.class) AlarmRuleDTO alarmRuleDTO) {
		AlarmRule rule = BeanUtil.copyProperties(alarmRuleDTO, AlarmRule.class, "sourceType", "alarmLevel");
		rule.setSourceType(AlarmSourceType.of(alarmRuleDTO.sourceType()));
		rule.setAlarmLevel(AlarmLevel.of(alarmRuleDTO.alarmLevel()));
		
		rule.setDurationSec(alarmRuleDTO.durationSec() == null ? 0 : alarmRuleDTO.durationSec());
		rule.setEnabled(alarmRuleDTO.enabled() == null || alarmRuleDTO.enabled());
		rule.setDeleted(false);
		
		alarmRuleService.save(rule);
		return Result.success("添加成功");
	}
	
	/**
	 * 更新告警规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping
	public Result<Void> updateRule(@RequestBody @Validated(RequestGroup.Update.class) AlarmRuleDTO alarmRuleDTO) {
		AlarmRule rule = BeanUtil.copyProperties(alarmRuleDTO, AlarmRule.class, "sourceType", "alarmLevel");
		rule.setSourceType(AlarmSourceType.of(alarmRuleDTO.sourceType()));
		rule.setAlarmLevel(AlarmLevel.of(alarmRuleDTO.alarmLevel()));
		
		alarmRuleService.updateById(rule);
		return Result.success("更新成功");
	}
	
	/**
	 * 删除告警规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@DeleteMapping
	public Result<Void> deleteRule(@RequestParam("ids") @NotEmpty(message = "删除的id值不能为空") List<Long> ids) {
		alarmRuleService.removeByIds(ids);
		return Result.success("删除成功");
	}
	
	/**
	 * 启用/停用规则
	 */
	@SaCheckRole(value = RoleCodes.ADMIN, type = StpKit.SYS_USER_TYPE)
	@PutMapping("/{id}/enabled")
	public Result<Void> changeEnabled(@PathVariable Long id,
	                                  @RequestParam("enabled") @NotNull(message = "启用状态不能为空") Boolean enabled) {
		alarmRuleService.changeEnabled(id, enabled);
		return Result.success("操作成功");
	}
	
	/**
	 * 分页查询告警规则
	 */
	@GetMapping("/page")
	public Result<PageResult<AlarmRule>> getRulePage(@NotNull(message = "页码不能为空") @Min(value = 1, message = "页码最小为1") Integer number,
	                                                 @NotNull(message = "每页大小不能为空") @Min(value = 1, message = "每页大小最小为1") @Max(value = 100, message = "每页大小最大为100") Integer limit,
	                                                 QueryAlarmRuleDTO condition) {
		PageResult<AlarmRule> result = alarmRuleService.getRulePage(number, limit, condition);
		return Result.success("查询成功", result);
	}
	
	/**
	 * 规则详情
	 */
	@GetMapping("/{id}")
	public Result<AlarmRule> getRuleDetails(@PathVariable Long id) {
		return Result.success("查询成功", alarmRuleService.getById(id));
	}
}
