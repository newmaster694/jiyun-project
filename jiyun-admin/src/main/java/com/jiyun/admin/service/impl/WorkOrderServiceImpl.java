package com.jiyun.admin.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.admin.utils.WorkOrderNoGenerator;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.dao.WorkOrderFlowMapper;
import com.jiyun.admin.dao.WorkOrderMapper;
import com.jiyun.admin.dao.WorkRuleMapper;
import com.jiyun.admin.domain.dto.AssignWorkOrderDTO;
import com.jiyun.admin.domain.dto.CreateWorkOrderDTO;
import com.jiyun.admin.domain.dto.CustomerWorkOrderDTO;
import com.jiyun.admin.domain.dto.HandleWorkOrderDTO;
import com.jiyun.admin.domain.dto.QueryWorkOrderDTO;
import com.jiyun.admin.domain.dto.ReviewWorkOrderDTO;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.domain.entity.WorkOrder;
import com.jiyun.admin.domain.entity.WorkOrderFlow;
import com.jiyun.admin.domain.entity.WorkRule;
import com.jiyun.admin.domain.enums.WorkOrderAction;
import com.jiyun.admin.domain.enums.WorkOrderStatus;
import com.jiyun.admin.domain.vo.WorkOrderDetailsVO;
import com.jiyun.admin.domain.vo.WorkOrderStatsVO;
import com.jiyun.admin.domain.vo.WorkOrderVO;
import com.jiyun.admin.service.IWorkOrderService;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.EmployeeScope;
import com.jiyun.common.security.JiyunSessions;
import com.jiyun.common.security.StpKit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Service
public class WorkOrderServiceImpl implements IWorkOrderService {
	
	/**
	 * 工单类型：客诉（对应 work_order.wo_type=4）
	 */
	private static final byte CUSTOMER_COMPLAINT_TYPE = 4;
	
	/**
	 * 客诉工单关联的业务类型
	 */
	private static final String BIZ_TYPE_ORDER = "ORDER";
	
	private final WorkOrderMapper workOrderMapper;
	private final WorkOrderFlowMapper workOrderFlowMapper;
	private final WorkRuleMapper workRuleMapper;
	private final SysUserMapper sysUserMapper;
	private final WorkOrderNoGenerator workOrderNoGenerator;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createWorkOrder(CreateWorkOrderDTO createWorkOrderDTO) {
		return insertWorkOrder(createWorkOrderDTO, null, "创建工单");
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createCustomerComplaint(CustomerWorkOrderDTO customerWorkOrderDTO) {
		// 客诉工单的类型、关联业务都固定，不接受调用方指定，避免内部接口被用来造任意类型工单
		CreateWorkOrderDTO createWorkOrderDTO = new CreateWorkOrderDTO(
				CUSTOMER_COMPLAINT_TYPE,
				customerWorkOrderDTO.title(),
				customerWorkOrderDTO.content(),
				null,
				null,
				BIZ_TYPE_ORDER,
				customerWorkOrderDTO.orderId(),
				customerWorkOrderDTO.warehouseId(),
				null,
				null,
				null);
		
		return insertWorkOrder(createWorkOrderDTO, customerWorkOrderDTO.customerId(), "客户提交客诉工单");
	}
	
	private Long insertWorkOrder(CreateWorkOrderDTO createWorkOrderDTO, Long customerId, String createRemark) {
		WorkOrder workOrder = BeanUtil.copyProperties(createWorkOrderDTO, WorkOrder.class);
		
		workOrder.setOrderNo(workOrderNoGenerator.next());
		workOrder.setStatus(WorkOrderStatus.PENDING_ASSIGN.getCode());
		workOrder.setPriority(createWorkOrderDTO.priority() == null ? (byte) 2 : createWorkOrderDTO.priority());
		workOrder.setAssigneeId(null);
		workOrder.setCustomerId(customerId);
		workOrder.setIsDelete(false);
		workOrder.setCreatorId(currentUserId());
		
		// 仓库归属决定这张工单能被哪些仓管员看到：显式传入优先，否则取建单员工会话快照里的
		// 所属仓库；两者都没有（规则引擎自动建单）就留空，退化为仅 ALL 范围可见的总部级工单
		if (workOrder.getWarehouseId() == null) {
			workOrder.setWarehouseId(currentWarehouseId());
		}
		
		workOrderMapper.insert(workOrder);
		recordFlow(workOrder, WorkOrderAction.CREATE, null, createRemark);
		
		//创建时直接指定处理人则立即完成分配
		if (createWorkOrderDTO.assigneeId() != null) {
			doAssign(workOrder, createWorkOrderDTO.assigneeId(), createWorkOrderDTO.deadline(), "创建时直接分配");
		}
		return workOrder.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void assign(AssignWorkOrderDTO assignWorkOrderDTO) {
		WorkOrder workOrder = getExisting(assignWorkOrderDTO.woId());
		doAssign(workOrder, assignWorkOrderDTO.assigneeId(), assignWorkOrderDTO.deadline(), assignWorkOrderDTO.remark());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void process(HandleWorkOrderDTO handleWorkOrderDTO) {
		transition(handleWorkOrderDTO.woId(), WorkOrderAction.PROCESS, handleWorkOrderDTO.remark(), null);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void submit(HandleWorkOrderDTO handleWorkOrderDTO) {
		transition(handleWorkOrderDTO.woId(), WorkOrderAction.SUBMIT, handleWorkOrderDTO.remark(), null);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void review(ReviewWorkOrderDTO reviewWorkOrderDTO) {
		WorkOrderAction action = Boolean.TRUE.equals(reviewWorkOrderDTO.pass())
				? WorkOrderAction.REVIEW_PASS
				: WorkOrderAction.REVIEW_REJECT;
		
		transition(reviewWorkOrderDTO.woId(), action, reviewWorkOrderDTO.reviewRemark(), workOrder -> {
			workOrder.setReviewerId(currentUserId());
			workOrder.setReviewTime(LocalDateTime.now());
			workOrder.setReviewRemark(reviewWorkOrderDTO.reviewRemark());
			if (action == WorkOrderAction.REVIEW_PASS) {
				workOrder.setFinishedAt(LocalDateTime.now());
			}
		});
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void close(HandleWorkOrderDTO handleWorkOrderDTO) {
		transition(handleWorkOrderDTO.woId(), WorkOrderAction.CLOSE, handleWorkOrderDTO.remark(), null);
	}
	
	@Override
	public PageResult<WorkOrderVO> getWorkOrderPage(Integer number, Integer limit, QueryWorkOrderDTO condition) {
		LambdaQueryWrapper<WorkOrder> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.orderNo()), WorkOrder::getOrderNo, condition.orderNo())
				.eq(condition.woType() != null, WorkOrder::getWoType, condition.woType())
				.eq(condition.status() != null, WorkOrder::getStatus, condition.status())
				.eq(condition.priority() != null, WorkOrder::getPriority, condition.priority())
				.eq(condition.assigneeId() != null, WorkOrder::getAssigneeId, condition.assigneeId())
				.eq(StrUtil.isNotBlank(condition.bizType()), WorkOrder::getBizType, condition.bizType())
				.eq(condition.bizId() != null, WorkOrder::getBizId, condition.bizId())
				.ge(condition.beginTime() != null, WorkOrder::getCreateAt, condition.beginTime())
				.le(condition.endTime() != null, WorkOrder::getCreateAt, condition.endTime())
				.orderByDesc(WorkOrder::getId);
		
		Page<WorkOrder> page = workOrderMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public WorkOrderDetailsVO getWorkOrderDetails(Long id) {
		WorkOrder workOrder = getExisting(id);
		
		WorkOrderDetailsVO details = BeanUtil.copyProperties(workOrder, WorkOrderDetailsVO.class);
		details.setStatusDesc(WorkOrderStatus.of(workOrder.getStatus()).getDesc());
		
		Map<Long, String> nameMap = resolveUserNames(List.of(workOrder));
		details.setAssigneeName(workOrder.getAssigneeId() == null ? null : nameMap.get(workOrder.getAssigneeId()));
		details.setCreatorName(creatorName(workOrder, nameMap));
		
		if (workOrder.getRuleId() != null) {
			WorkRule rule = workRuleMapper.selectById(workOrder.getRuleId());
			if (rule != null) {
				details.setRuleName(rule.getRuleName());
			}
		}
		
		LambdaQueryWrapper<WorkOrderFlow> flowWrapper = new LambdaQueryWrapper<>();
		flowWrapper.eq(WorkOrderFlow::getWoId, id).orderByAsc(WorkOrderFlow::getId);
		details.setFlows(workOrderFlowMapper.selectList(flowWrapper));
		
		return details;
	}
	
	@Override
	public PageResult<WorkOrderVO> getMyWorkOrderPage(Integer number, Integer limit, Byte status, Long customerId) {
		LambdaQueryWrapper<WorkOrder> queryWrapper = new LambdaQueryWrapper<>();
		// 显式按发起人过滤，不依赖数据权限插件的 customer_id 规则：
		// 客户能看到的只应该是自己提的工单，这一层写死比配置可靠
		queryWrapper.eq(WorkOrder::getCustomerId, customerId)
				.eq(status != null, WorkOrder::getStatus, status)
				.orderByDesc(WorkOrder::getId);
		
		Page<WorkOrder> page = workOrderMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public WorkOrderDetailsVO getMyWorkOrderDetails(Long id, Long customerId) {
		WorkOrder workOrder = getExisting(id);
		if (!customerId.equals(workOrder.getCustomerId())) {
			throw new ServiceException("无权查看他人的工单");
		}
		return getWorkOrderDetails(id);
	}
	
	@Override
	public WorkOrderStatsVO getStats() {
		WorkOrderStatsVO stats = new WorkOrderStatsVO();
		stats.setTotal(workOrderMapper.selectCount(null));
		
		Map<String, Long> statusCount = new LinkedHashMap<>();
		for (Map<String, Object> row : workOrderMapper.countGroupByStatus()) {
			byte code = ((Number) row.get("status")).byteValue();
			statusCount.put(WorkOrderStatus.of(code).getDesc(), ((Number) row.get("cnt")).longValue());
		}
		stats.setStatusCount(statusCount);
		
		Map<Byte, Long> typeCount = new LinkedHashMap<>();
		for (Map<String, Object> row : workOrderMapper.countGroupByType()) {
			typeCount.put(((Number) row.get("wo_type")).byteValue(), ((Number) row.get("cnt")).longValue());
		}
		stats.setTypeCount(typeCount);
		
		stats.setAvgHandleHours(workOrderMapper.selectAvgHandleHours());
		return stats;
	}
	
	/**
	 * 执行一次状态流转：校验合法性 → 更新工单 → 记录流转轨迹
	 */
	private void transition(Long woId, WorkOrderAction action, String remark, Consumer<WorkOrder> mutator) {
		WorkOrder workOrder = getExisting(woId);
		Byte fromStatus = workOrder.getStatus();
		
		WorkOrderStatus to = action.transition(WorkOrderStatus.of(fromStatus));
		workOrder.setStatus(to.getCode());
		
		if (mutator != null) {
			mutator.accept(workOrder);
		}
		
		casUpdate(workOrder, fromStatus);
		recordFlow(workOrder, action, fromStatus, StrUtil.blankToDefault(remark, action.getDesc()));
	}
	
	private void doAssign(WorkOrder workOrder, Long assigneeId, LocalDateTime deadline, String remark) {
		SysUser assignee = sysUserMapper.selectById(assigneeId);
		if (assignee == null) {
			throw new ServiceException("处理人不存在或者已被删除");
		}
		
		Byte fromStatus = workOrder.getStatus();
		WorkOrderStatus to = WorkOrderAction.ASSIGN.transition(WorkOrderStatus.of(fromStatus));
		
		workOrder.setStatus(to.getCode());
		workOrder.setAssigneeId(assigneeId);
		workOrder.setAssignedAt(LocalDateTime.now());
		if (deadline != null) {
			workOrder.setDeadline(deadline);
		}
		casUpdate(workOrder, fromStatus);
		
		String assigneeName = StrUtil.blankToDefault(assignee.getRealName(), assignee.getUsername());
		recordFlow(workOrder, WorkOrderAction.ASSIGN, fromStatus,
				StrUtil.blankToDefault(remark, "分配给 " + assigneeName));
	}
	
	/**
	 * CAS 式更新工单：where 条件带上流转前的原状态，
	 * 影响行数为 0 说明状态已被并发操作修改，抛异常回滚整个事务，避免互相覆盖
	 */
	private void casUpdate(WorkOrder workOrder, Byte fromStatus) {
		LambdaUpdateWrapper<WorkOrder> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(WorkOrder::getId, workOrder.getId())
				.eq(WorkOrder::getStatus, fromStatus);
		
		if (workOrderMapper.update(workOrder, updateWrapper) == 0) {
			throw new ServiceException("工单状态已被其他操作变更，请刷新后重试");
		}
	}
	
	private void recordFlow(WorkOrder workOrder, WorkOrderAction action, Byte fromStatus, String remark) {
		Long operatorId = currentUserId();
		
		WorkOrderFlow flow = new WorkOrderFlow();
		flow.setWoId(workOrder.getId());
		flow.setAction(action.name());
		flow.setFromStatus(fromStatus);
		flow.setToStatus(workOrder.getStatus());
		flow.setOperatorId(operatorId);
		flow.setOperatorName(operatorName(operatorId));
		flow.setRemark(remark);
		
		workOrderFlowMapper.insert(flow);
	}
	
	private WorkOrder getExisting(Long id) {
		WorkOrder workOrder = workOrderMapper.selectById(id);
		if (workOrder == null) {
			throw new ServiceException("工单不存在或者已被删除");
		}
		return workOrder;
	}
	
	/**
	 * 当前登录员工id，未登录（如规则引擎自动建单）时返回 null
	 */
	private Long currentUserId() {
		try {
			return StpKit.SYS_USER.isLogin() ? StpKit.SYS_USER.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * 当前建单员工所属仓库，无会话快照时返回 null
	 */
	private Long currentWarehouseId() {
		EmployeeScope scope = JiyunSessions.currentEmployeeScope();
		return scope == null ? null : scope.warehouseId();
	}
	
	private String operatorName(Long operatorId) {
		if (operatorId == null) {
			return "系统";
		}
		SysUser user = sysUserMapper.selectById(operatorId);
		return user == null ? "系统" : StrUtil.blankToDefault(user.getRealName(), user.getUsername());
	}
	
	private String creatorName(WorkOrder workOrder, Map<Long, String> nameMap) {
		return workOrder.getCreatorId() == null ? "系统" : nameMap.getOrDefault(workOrder.getCreatorId(), "系统");
	}
	
	private List<WorkOrderVO> toVOList(List<WorkOrder> list) {
		Map<Long, String> nameMap = resolveUserNames(list);
		
		return list.stream().map(workOrder -> {
			WorkOrderVO vo = BeanUtil.copyProperties(workOrder, WorkOrderVO.class);
			vo.setStatusDesc(WorkOrderStatus.of(workOrder.getStatus()).getDesc());
			vo.setAssigneeName(workOrder.getAssigneeId() == null ? null : nameMap.get(workOrder.getAssigneeId()));
			vo.setCreatorName(creatorName(workOrder, nameMap));
			return vo;
		}).toList();
	}
	
	/**
	 * 批量解析工单相关的用户名，避免逐条查询
	 */
	private Map<Long, String> resolveUserNames(List<WorkOrder> list) {
		Set<Long> userIds = new HashSet<>();
		for (WorkOrder workOrder : list) {
			if (workOrder.getAssigneeId() != null) {
				userIds.add(workOrder.getAssigneeId());
			}
			if (workOrder.getCreatorId() != null) {
				userIds.add(workOrder.getCreatorId());
			}
			if (workOrder.getReviewerId() != null) {
				userIds.add(workOrder.getReviewerId());
			}
		}
		if (userIds.isEmpty()) {
			return Map.of();
		}
		
		return sysUserMapper.selectByIds(userIds).stream()
				.collect(Collectors.toMap(SysUser::getId,
						user -> StrUtil.blankToDefault(user.getRealName(), user.getUsername())));
	}
}
