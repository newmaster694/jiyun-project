package com.jiyun.warehouse.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

/**
 * 分拣任务流转动作，集中定义状态机的全部合法流转（任务书 2.3）：
 * <pre>
 * 排队中 ──ISSUE──> 已下发 ──START──> 执行中
 * 已下发/执行中 ──FINISH──> 成功（红外确认落货）
 * 已下发/执行中 ──JAM──> 卡货 ──INTERVENE──> 人工介入(闭环)
 * 排队中/已下发 ──CANCEL──> 取消
 * </pre>
 */
@Getter
@RequiredArgsConstructor
public enum SortTaskAction {
	
	ISSUE("下发指令", Set.of(SortTaskStatus.QUEUED), SortTaskStatus.ISSUED),
	START("开始执行", Set.of(SortTaskStatus.ISSUED), SortTaskStatus.EXECUTING),
	FINISH("分拣成功", Set.of(SortTaskStatus.ISSUED, SortTaskStatus.EXECUTING), SortTaskStatus.SUCCESS),
	JAM("卡货上报", Set.of(SortTaskStatus.ISSUED, SortTaskStatus.EXECUTING), SortTaskStatus.JAMMED),
	INTERVENE("人工介入", Set.of(SortTaskStatus.JAMMED), SortTaskStatus.INTERVENED),
	CANCEL("取消任务", Set.of(SortTaskStatus.QUEUED, SortTaskStatus.ISSUED), SortTaskStatus.CANCELED);
	
	private final String desc;
	
	/**
	 * 允许执行该动作的前置状态集合
	 */
	private final Set<SortTaskStatus> allowedFrom;
	
	/**
	 * 执行该动作后到达的目标状态
	 */
	private final SortTaskStatus to;
	
	/**
	 * 校验当前状态能否执行该动作，通过则返回目标状态
	 */
	public SortTaskStatus transition(SortTaskStatus current) {
		if (!allowedFrom.contains(current)) {
			throw new ServiceException("当前分拣任务状态[" + current.getDesc() + "]不允许执行[" + desc + "]操作");
		}
		return to;
	}
}
