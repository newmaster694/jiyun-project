package com.jiyun.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jiyun.order.dao.OmsParcelMapper;
import com.jiyun.order.dao.OrderMapper;
import com.jiyun.order.domain.entity.OmsParcel;
import com.jiyun.order.domain.entity.Order;
import com.jiyun.order.domain.enums.OrderAction;
import com.jiyun.order.domain.enums.OrderStatus;
import com.jiyun.order.domain.enums.ParcelStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 包裹 → 订单状态联动器：按订单下全部包裹的进度聚合推进订单状态机。
 * <p>
 * 推进规则（一次同步可连续推进多级）：
 * <ul>
 *   <li>任一包裹 ≥ 称重完成 → 订单 已审核→已入库</li>
 *   <li>任一包裹 ≥ 待分拣 → 订单 已入库→分拣中</li>
 *   <li>全部包裹 ≥ 已出库 → 订单 分拣中→已出库</li>
 *   <li>全部包裹 ≥ 运输中 → 订单 已出库→运输中</li>
 *   <li>全部包裹 = 已签收 → 订单 运输中→已签收</li>
 * </ul>
 * 不满足前置状态时静默跳过（幂等，可重复调用）。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class OrderStatusSyncer {
	
	private final OrderMapper orderMapper;
	private final OmsParcelMapper omsParcelMapper;
	
	public void syncFromParcels(Long orderId) {
		Order order = orderMapper.selectById(orderId);
		if (order == null || OrderStatus.of(order.getStatus()).isFinal()) {
			return;
		}
		
		LambdaQueryWrapper<OmsParcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(OmsParcel::getOrderId, orderId);
		List<OmsParcel> parcels = omsParcelMapper.selectList(queryWrapper);
		if (parcels.isEmpty()) {
			return;
		}
		
		boolean anyWeighed = parcels.stream()
				.anyMatch(p -> p.getStatus() >= ParcelStatus.WEIGH_DONE.getCode());
		boolean anySorting = parcels.stream()
				.anyMatch(p -> p.getStatus() >= ParcelStatus.PENDING_SORT.getCode());
		boolean allDispatched = parcels.stream()
				.allMatch(p -> p.getStatus() >= ParcelStatus.DISPATCHED.getCode());
		boolean allInTransit = parcels.stream()
				.allMatch(p -> p.getStatus() >= ParcelStatus.IN_TRANSIT.getCode());
		boolean allSigned = parcels.stream()
				.allMatch(p -> p.getStatus() == ParcelStatus.SIGNED.getCode());
		
		tryAdvance(order, OrderAction.WAREHOUSE, anyWeighed);
		tryAdvance(order, OrderAction.SORT_START, anySorting);
		tryAdvance(order, OrderAction.DISPATCH, allDispatched);
		tryAdvance(order, OrderAction.TRANSPORT, allInTransit);
		tryAdvance(order, OrderAction.SIGN, allSigned);
	}
	
	/**
	 * 条件满足且状态机允许时 CAS 推进一步；推进成功后同步内存状态，支持本次连续多级推进
	 */
	private void tryAdvance(Order order, OrderAction action, boolean condition) {
		if (!condition) {
			return;
		}
		OrderStatus current = OrderStatus.of(order.getStatus());
		if (!action.canTransition(current)) {
			return;
		}
		
		LambdaUpdateWrapper<Order> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(Order::getId, order.getId())
				.eq(Order::getStatus, current.getCode())
				.set(Order::getStatus, action.getTo().getCode());
		if (action == OrderAction.SIGN) {
			updateWrapper.set(Order::getSignTime, LocalDateTime.now());
		}
		
		if (orderMapper.update(null, updateWrapper) > 0) {
			order.setStatus(action.getTo().getCode());
			log.info("订单[{}]经包裹联动推进为[{}]", order.getOrderNo(), action.getTo().getDesc());
		}
	}
}
