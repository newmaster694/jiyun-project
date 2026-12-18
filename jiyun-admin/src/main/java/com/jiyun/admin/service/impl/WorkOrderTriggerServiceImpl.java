package com.jiyun.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyun.admin.dao.SysRoleMapper;
import com.jiyun.admin.dao.SysUserRoleMapper;
import com.jiyun.admin.dao.WorkOrderMapper;
import com.jiyun.admin.domain.dto.CreateWorkOrderDTO;
import com.jiyun.admin.domain.dto.TriggerWorkOrderDTO;
import com.jiyun.admin.domain.entity.SysRole;
import com.jiyun.admin.domain.entity.WorkOrder;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.admin.domain.enums.WorkOrderStatus;
import com.jiyun.admin.service.IWorkOrderService;
import com.jiyun.admin.service.IWorkOrderTriggerService;
import com.jiyun.admin.service.IWorkRuleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class WorkOrderTriggerServiceImpl implements IWorkOrderTriggerService {
	
	private final IWorkRuleService workRuleService;
	private final IWorkOrderService workOrderService;
	private final SysRoleMapper sysRoleMapper;
	private final SysUserRoleMapper sysUserRoleMapper;
	private final WorkOrderMapper workOrderMapper;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public List<Long> triggerByRules(TriggerWorkOrderDTO triggerWorkOrderDTO) {
		List<WorkRule> matchedRules = workRuleService.matchRules(triggerWorkOrderDTO.facts());
		
		List<Long> createdIds = new ArrayList<>();
		for (WorkRule rule : matchedRules) {
			if (Boolean.TRUE.equals(rule.getPrintLabel())) {
				//由 IoT 模块通过 MQTT 下发 STM32 打印异常标签，此处仅记录待接入
				log.info("规则[{}]命中，需触发STM32打印异常标签，业务：{}/{}",
						rule.getRuleName(), triggerWorkOrderDTO.bizType(), triggerWorkOrderDTO.bizId());
			}
			
			CreateWorkOrderDTO createWorkOrderDTO = new CreateWorkOrderDTO(
					rule.getWoType(),
					StrUtil.blankToDefault(triggerWorkOrderDTO.title(), rule.getRuleName() + "-自动工单"),
					triggerWorkOrderDTO.content(),
					rule.getId(),
					triggerWorkOrderDTO.alarmId(),
					triggerWorkOrderDTO.bizType(),
					triggerWorkOrderDTO.bizId(),
					triggerWorkOrderDTO.warehouseId(),
					rule.getPriority(),
					pickAssignee(rule.getAutoAssignRole()),
					null);
			
			createdIds.add(workOrderService.createWorkOrder(createWorkOrderDTO));
		}
		return createdIds;
	}
	
	/**
	 * 按规则配置的自动分配角色挑选处理人：取该角色下未完成工单最少的员工
	 */
	private Long pickAssignee(String roleCode) {
		if (StrUtil.isBlank(roleCode)) {
			return null;
		}
		
		LambdaQueryWrapper<SysRole> roleWrapper = new LambdaQueryWrapper<>();
		roleWrapper.eq(SysRole::getRoleCode, roleCode);
		SysRole role = sysRoleMapper.selectOne(roleWrapper);
		if (role == null) {
			log.warn("规则配置的自动分配角色不存在：{}", roleCode);
			return null;
		}
		
		List<Long> userIds = sysUserRoleMapper.selectUserList(role.getId());
		if (userIds.isEmpty()) {
			log.warn("角色[{}]下没有可分配的员工", roleCode);
			return null;
		}
		
		//统计每个候选人手上未完结（状态 0-3）的工单量，选最闲的
		LambdaQueryWrapper<WorkOrder> loadWrapper = new LambdaQueryWrapper<>();
		loadWrapper.in(WorkOrder::getAssigneeId, userIds)
				.lt(WorkOrder::getStatus, WorkOrderStatus.FINISHED.getCode());
		
		Map<Long, Long> loadMap = workOrderMapper.selectList(loadWrapper).stream()
				.collect(Collectors.groupingBy(WorkOrder::getAssigneeId, Collectors.counting()));
		
		return userIds.stream()
				.min(Comparator.comparingLong(id -> loadMap.getOrDefault(id, 0L)))
				.orElse(null);
	}
}
