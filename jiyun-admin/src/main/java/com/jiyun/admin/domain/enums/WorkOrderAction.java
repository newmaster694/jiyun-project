package com.jiyun.admin.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

/**
 * 工单流转动作（work_order_flow.action），集中定义状态机的全部合法流转：
 * <pre>
 * CREATE ──> 待分配
 * 待分配/已驳回 ──ASSIGN──> 待处理 ──PROCESS──> 处理中 ──SUBMIT──> 待复核
 * 待复核 ──REVIEW_PASS──> 已完成        待复核 ──REVIEW_REJECT──> 已驳回
 * 任意未关闭状态 ──CLOSE──> 已关闭
 * </pre>
 */
@Getter
@RequiredArgsConstructor
public enum WorkOrderAction {
	
	CREATE("创建工单", Set.of(), WorkOrderStatus.PENDING_ASSIGN),
	ASSIGN("分配工单", Set.of(WorkOrderStatus.PENDING_ASSIGN, WorkOrderStatus.REJECTED), WorkOrderStatus.PENDING_PROCESS),
	PROCESS("开始处理", Set.of(WorkOrderStatus.PENDING_PROCESS), WorkOrderStatus.PROCESSING),
	SUBMIT("提交复核", Set.of(WorkOrderStatus.PROCESSING), WorkOrderStatus.PENDING_REVIEW),
	REVIEW_PASS("复核通过", Set.of(WorkOrderStatus.PENDING_REVIEW), WorkOrderStatus.FINISHED),
	REVIEW_REJECT("复核驳回", Set.of(WorkOrderStatus.PENDING_REVIEW), WorkOrderStatus.REJECTED),
	CLOSE("关闭工单", Set.of(WorkOrderStatus.PENDING_ASSIGN, WorkOrderStatus.PENDING_PROCESS,
			WorkOrderStatus.PROCESSING, WorkOrderStatus.PENDING_REVIEW,
			WorkOrderStatus.FINISHED, WorkOrderStatus.REJECTED), WorkOrderStatus.CLOSED);
	
	private final String desc;
	
	/**
	 * 允许执行该动作的前置状态集合，空集合表示仅用于新建场景
	 */
	private final Set<WorkOrderStatus> allowedFrom;
	
	/**
	 * 执行该动作后到达的目标状态
	 */
	private final WorkOrderStatus to;
	
	/**
	 * 校验当前状态能否执行该动作，通过则返回目标状态
	 */
	public WorkOrderStatus transition(WorkOrderStatus current) {
		if (!allowedFrom.contains(current)) {
			throw new ServiceException("当前工单状态[" + current.getDesc() + "]不允许执行[" + desc + "]操作");
		}
		return to;
	}
}
