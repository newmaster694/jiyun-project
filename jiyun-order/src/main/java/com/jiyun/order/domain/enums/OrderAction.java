package com.jiyun.order.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Set;

/**
 * 订单流转动作，集中定义订单状态机的全部合法流转（任务书 2.4-(1)）：
 * <pre>
 * 待审核 ──AUDIT──> 已审核 ──WAREHOUSE──> 已入库 ──SORT_START──> 分拣中
 *   ──DISPATCH──> 已出库 ──TRANSPORT──> 运输中 ──SIGN──> 已签收
 * 待审核/已审核 ──CANCEL──> 已取消
 * </pre>
 * WAREHOUSE/SORT_START/DISPATCH 等仓内动作由包裹状态联动自动推进（OrderStatusSyncer），
 * TRANSPORT/SIGN 由 logistics 模块后续调用内部接口推进。
 */
@Getter
@RequiredArgsConstructor
public enum OrderAction {
	
	CREATE("创建订单", Set.of(), OrderStatus.PENDING_AUDIT),
	AUDIT("审核通过", Set.of(OrderStatus.PENDING_AUDIT), OrderStatus.AUDITED),
	CANCEL("取消订单", Set.of(OrderStatus.PENDING_AUDIT, OrderStatus.AUDITED), OrderStatus.CANCELED),
	WAREHOUSE("包裹入库", Set.of(OrderStatus.AUDITED), OrderStatus.WAREHOUSED),
	SORT_START("开始分拣", Set.of(OrderStatus.WAREHOUSED), OrderStatus.SORTING),
	DISPATCH("出库发运", Set.of(OrderStatus.SORTING), OrderStatus.DISPATCHED),
	TRANSPORT("开始运输", Set.of(OrderStatus.DISPATCHED), OrderStatus.IN_TRANSIT),
	SIGN("签收", Set.of(OrderStatus.IN_TRANSIT), OrderStatus.SIGNED);
	
	private final String desc;
	private final Set<OrderStatus> allowedFrom;
	private final OrderStatus to;
	
	/**
	 * 当前状态能否执行该动作（联动推进用，不抛异常）
	 */
	public boolean canTransition(OrderStatus current) {
		return allowedFrom.contains(current);
	}
	
	/**
	 * 校验当前状态能否执行该动作，通过则返回目标状态
	 */
	public OrderStatus transition(OrderStatus current) {
		if (!canTransition(current)) {
			throw new ServiceException("当前订单状态[" + current.getDesc() + "]不允许执行[" + desc + "]操作");
		}
		return to;
	}
}
