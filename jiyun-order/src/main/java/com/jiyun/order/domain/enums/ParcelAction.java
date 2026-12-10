package com.jiyun.order.domain.enums;

import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Set;

/**
 * 包裹流转动作，集中定义包裹状态机的全部合法流转：
 * <pre>
 * 待入库 ──INBOUND──> 已入库 ──WEIGH──> 称重完成 ──TO_SORT──> 待分拣
 *   ──SORT_START──> 分拣中 ──SORT_DONE──> 已分拣 ──OUTBOUND──> 已出库
 *   ──TRANSPORT──> 运输中 ──SIGN──> 已签收
 * 质检称重可先于入库登记发生，故 WEIGH 也允许从"待入库"直达"称重完成"
 * </pre>
 */
@Getter
@RequiredArgsConstructor
public enum ParcelAction {
	
	INBOUND("入库登记", Set.of(ParcelStatus.PENDING_INBOUND), ParcelStatus.INBOUNDED),
	WEIGH("称重质检", Set.of(ParcelStatus.PENDING_INBOUND, ParcelStatus.INBOUNDED), ParcelStatus.WEIGH_DONE),
	TO_SORT("进入分拣队列", Set.of(ParcelStatus.WEIGH_DONE), ParcelStatus.PENDING_SORT),
	SORT_START("开始分拣", Set.of(ParcelStatus.PENDING_SORT), ParcelStatus.SORTING),
	SORT_DONE("分拣完成", Set.of(ParcelStatus.SORTING), ParcelStatus.SORTED),
	OUTBOUND("出库", Set.of(ParcelStatus.SORTED), ParcelStatus.DISPATCHED),
	TRANSPORT("开始运输", Set.of(ParcelStatus.DISPATCHED), ParcelStatus.IN_TRANSIT),
	SIGN("签收", Set.of(ParcelStatus.IN_TRANSIT), ParcelStatus.SIGNED);
	
	private final String desc;
	private final Set<ParcelStatus> allowedFrom;
	private final ParcelStatus to;
	
	public static ParcelAction of(String name) {
		return Arrays.stream(values())
				.filter(item -> item.name().equals(name))
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的包裹流转动作：" + name));
	}
	
	public boolean canTransition(ParcelStatus current) {
		return allowedFrom.contains(current);
	}
	
	/**
	 * 校验当前状态能否执行该动作，通过则返回目标状态
	 */
	public ParcelStatus transition(ParcelStatus current) {
		if (!canTransition(current)) {
			throw new ServiceException("当前包裹状态[" + current.getDesc() + "]不允许执行[" + desc + "]操作");
		}
		return to;
	}
}
