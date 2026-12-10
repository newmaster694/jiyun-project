package com.jiyun.logistics.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.logistics.dao.LgtRiderMapper;
import com.jiyun.logistics.dao.LgtRoutePlanMapper;
import com.jiyun.logistics.dao.LgtRouteStopMapper;
import com.jiyun.logistics.domain.dto.StopActionDTO;
import com.jiyun.logistics.domain.entity.LgtRider;
import com.jiyun.logistics.domain.entity.LgtRoutePlan;
import com.jiyun.logistics.domain.entity.LgtRouteStop;
import com.jiyun.logistics.domain.enums.RiderWorkStatus;
import com.jiyun.logistics.domain.enums.RoutePlanStatus;
import com.jiyun.logistics.domain.enums.RouteStopStatus;
import com.jiyun.logistics.domain.vo.RouteStopVO;
import com.jiyun.logistics.feign.FeignResult;
import com.jiyun.logistics.feign.OrderParcelClient;
import com.jiyun.logistics.service.IRouteStopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Slf4j
@RequiredArgsConstructor
@Service
public class RouteStopServiceImpl implements IRouteStopService {
	
	/**
	 * 允许"到达/签收/异常"操作的前置状态
	 */
	private static final Set<RouteStopStatus> OPERABLE_FROM = Set.of(RouteStopStatus.PENDING, RouteStopStatus.ARRIVED);
	
	private final LgtRouteStopMapper lgtRouteStopMapper;
	private final LgtRoutePlanMapper lgtRoutePlanMapper;
	private final LgtRiderMapper lgtRiderMapper;
	private final OrderParcelClient orderParcelClient;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void arrive(StopActionDTO stopActionDTO) {
		LgtRouteStop stop = getOperableStop(stopActionDTO.stopId());
		
		stop.setStatus(RouteStopStatus.ARRIVED.getCode());
		stop.setActualArriveAt(LocalDateTime.now());
		lgtRouteStopMapper.updateById(stop);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void sign(StopActionDTO stopActionDTO) {
		LgtRouteStop stop = getOperableStop(stopActionDTO.stopId());
		
		stop.setStatus(RouteStopStatus.SIGNED.getCode());
		if (stop.getActualArriveAt() == null) {
			stop.setActualArriveAt(LocalDateTime.now());
		}
		lgtRouteStopMapper.updateById(stop);
		
		//联动订单服务：该订单全部包裹签收（运输中 → 已签收），全部签收后订单自动流转"已签收"
		advanceOrderParcels(stop.getOrderId(), "SIGN");
		
		tryFinishPlan(stop.getPlanId());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void markAbnormal(StopActionDTO stopActionDTO) {
		LgtRouteStop stop = getOperableStop(stopActionDTO.stopId());
		
		stop.setStatus(RouteStopStatus.ABNORMAL.getCode());
		lgtRouteStopMapper.updateById(stop);
		
		tryFinishPlan(stop.getPlanId());
	}
	
	@Override
	public List<RouteStopVO> listByPlan(Long planId) {
		LambdaQueryWrapper<LgtRouteStop> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtRouteStop::getPlanId, planId).orderByAsc(LgtRouteStop::getSeq);
		
		return lgtRouteStopMapper.selectList(queryWrapper).stream().map(stop -> {
			RouteStopVO vo = BeanUtil.copyProperties(stop, RouteStopVO.class);
			vo.setStatusDesc(RouteStopStatus.of(stop.getStatus()).getDesc());
			return vo;
		}).toList();
	}
	
	/**
	 * 全部途经点到达终态（已签收/异常）后：方案完成、骑手恢复空闲
	 */
	private void tryFinishPlan(Long planId) {
		LambdaQueryWrapper<LgtRouteStop> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtRouteStop::getPlanId, planId);
		List<LgtRouteStop> stops = lgtRouteStopMapper.selectList(queryWrapper);
		
		boolean allFinal = stops.stream()
				.allMatch(stop -> RouteStopStatus.of(stop.getStatus()).isFinal());
		if (!allFinal) {
			return;
		}
		
		//CAS：配送中 → 已完成（未发车的方案不会走到这里，CAS 兜底防并发）
		LambdaUpdateWrapper<LgtRoutePlan> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(LgtRoutePlan::getId, planId)
				.eq(LgtRoutePlan::getStatus, RoutePlanStatus.DELIVERING.getCode())
				.set(LgtRoutePlan::getStatus, RoutePlanStatus.FINISHED.getCode())
				.set(LgtRoutePlan::getFinishedAt, LocalDateTime.now());
		
		if (lgtRoutePlanMapper.update(null, updateWrapper) > 0) {
			LgtRoutePlan plan = lgtRoutePlanMapper.selectById(planId);
			if (plan != null && plan.getRiderId() != null) {
				LgtRider rider = lgtRiderMapper.selectById(plan.getRiderId());
				if (rider != null && rider.getWorkStatus() == RiderWorkStatus.DELIVERING.getCode()) {
					rider.setWorkStatus(RiderWorkStatus.FREE.getCode());
					lgtRiderMapper.updateById(rider);
				}
			}
			log.info("配送方案[{}]全部途经点已终结，方案自动完成", planId);
		}
	}
	
	private LgtRouteStop getOperableStop(Long stopId) {
		if (stopId == null) {
			throw new ServiceException("途经点id不能为空");
		}
		LgtRouteStop stop = lgtRouteStopMapper.selectById(stopId);
		if (stop == null) {
			throw new ServiceException("途经点不存在");
		}
		if (!OPERABLE_FROM.contains(RouteStopStatus.of(stop.getStatus()))) {
			throw new ServiceException("途经点已[" + RouteStopStatus.of(stop.getStatus()).getDesc() + "]，不能重复操作");
		}
		return stop;
	}
	
	/**
	 * 联动订单服务推进包裹签收；服务不可用或状态不满足时降级为日志
	 */
	private void advanceOrderParcels(Long orderId, String action) {
		try {
			FeignResult<List<OrderParcelClient.ParcelBrief>> listResult = orderParcelClient.listByOrder(orderId);
			if (listResult == null || !listResult.isSuccess() || listResult.data() == null) {
				log.warn("查询订单包裹失败，跳过签收联动：orderId={}", orderId);
				return;
			}
			for (OrderParcelClient.ParcelBrief parcel : listResult.data()) {
				try {
					orderParcelClient.advance(new OrderParcelClient.ParcelAdvanceRequest(
							parcel.parcelId(), action, null, null));
				} catch (Exception e) {
					log.warn("包裹签收联动失败（状态不满足或服务不可用）：parcelId={}，action={}", parcel.parcelId(), action);
				}
			}
		} catch (Exception e) {
			log.warn("订单包裹签收联动失败（order服务不可用）：orderId={}", orderId, e);
		}
	}
}
