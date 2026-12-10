package com.jiyun.logistics.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.logistics.dao.LgtRiderMapper;
import com.jiyun.logistics.dao.LgtRoutePlanMapper;
import com.jiyun.logistics.dao.LgtRouteStopMapper;
import com.jiyun.logistics.dao.LgtVehicleMapper;
import com.jiyun.logistics.domain.dto.AssignRouteDTO;
import com.jiyun.logistics.domain.dto.QueryRoutePlanDTO;
import com.jiyun.logistics.domain.dto.ReorderStopsDTO;
import com.jiyun.logistics.domain.dto.RoutePlanCreateDTO;
import com.jiyun.logistics.domain.dto.RouteStopItemDTO;
import com.jiyun.logistics.domain.entity.LgtRider;
import com.jiyun.logistics.domain.entity.LgtRoutePlan;
import com.jiyun.logistics.domain.entity.LgtRouteStop;
import com.jiyun.logistics.domain.entity.LgtVehicle;
import com.jiyun.logistics.domain.enums.RiderWorkStatus;
import com.jiyun.logistics.domain.enums.RouteAlgorithm;
import com.jiyun.logistics.domain.enums.RoutePlanStatus;
import com.jiyun.logistics.domain.enums.RouteStopStatus;
import com.jiyun.logistics.domain.vo.RoutePlanDetailsVO;
import com.jiyun.logistics.domain.vo.RoutePlanVO;
import com.jiyun.logistics.domain.vo.RouteStopVO;
import com.jiyun.logistics.feign.FeignResult;
import com.jiyun.logistics.feign.OrderParcelClient;
import com.jiyun.logistics.route.RouteOptimizer;
import com.jiyun.logistics.service.IRoutePlanService;
import com.jiyun.logistics.utils.GeoUtils;
import com.jiyun.logistics.utils.RedisSeqNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class RoutePlanServiceImpl implements IRoutePlanService {
	
	/**
	 * ETA 估算参数：市区平均时速(km/h) 与每个配送点的服务时长(分钟)
	 */
	private static final double AVG_SPEED_KMH = 40.0;
	private static final int SERVICE_MINUTES = 5;
	
	private final LgtRoutePlanMapper lgtRoutePlanMapper;
	private final LgtRouteStopMapper lgtRouteStopMapper;
	private final LgtRiderMapper lgtRiderMapper;
	private final LgtVehicleMapper lgtVehicleMapper;
	private final RedisSeqNoGenerator redisSeqNoGenerator;
	private final OrderParcelClient orderParcelClient;
	
	/**
	 * Spring 自动收集全部 RouteOptimizer 实现，按算法名路由（策略模式）
	 */
	private final List<RouteOptimizer> routeOptimizers;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createPlan(RoutePlanCreateDTO routePlanCreateDTO) {
		RouteAlgorithm algorithm = RouteAlgorithm.of(
				StrUtil.blankToDefault(routePlanCreateDTO.algorithm(), RouteAlgorithm.NN.name()).toUpperCase());
		if (!algorithm.isImplemented()) {
			throw new ServiceException("算法[" + algorithm.getDesc() + "]尚未实现，当前支持 GREEDY/NN/GA");
		}
		
		List<RouteStopItemDTO> items = routePlanCreateDTO.stops();
		BigDecimal totalWeight = items.stream()
				.map(item -> item.weight() == null ? BigDecimal.ZERO : item.weight())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		
		checkVehicle(routePlanCreateDTO.vehicleId(), totalWeight);
		checkRiderFree(routePlanCreateDTO.riderId());
		
		//构建距离矩阵：下标0=出发仓库，1..n=配送点
		double[][] matrix = buildDistanceMatrix(routePlanCreateDTO, items);
		int[] order = optimizerFor(algorithm.name()).optimize(matrix);
		
		LgtRoutePlan plan = new LgtRoutePlan();
		plan.setPlanNo(redisSeqNoGenerator.next("RP"));
		plan.setWarehouseId(routePlanCreateDTO.warehouseId());
		plan.setRiderId(routePlanCreateDTO.riderId());
		plan.setVehicleId(routePlanCreateDTO.vehicleId());
		plan.setAlgorithm(algorithm.name());
		plan.setTriggerSource(routePlanCreateDTO.triggerSource() == null ? (byte) 2 : routePlanCreateDTO.triggerSource());
		plan.setDeviceId(routePlanCreateDTO.deviceId());
		plan.setTotalWeight(totalWeight);
		plan.setStatus(RoutePlanStatus.GENERATED.getCode());
		
		double totalKm = RouteOptimizer.routeLength(order, matrix);
		plan.setTotalDistance(GeoUtils.round(totalKm));
		plan.setTotalDuration(estimateMinutes(totalKm, items.size()));
		lgtRoutePlanMapper.insert(plan);
		
		//按优化后的顺序落库途经点，逐段计算里程与 ETA
		LocalDateTime eta = LocalDateTime.now();
		for (int seq = 0; seq < order.length; seq++) {
			RouteStopItemDTO item = items.get(order[seq]);
			double segmentKm = seq == 0
					? matrix[0][order[0] + 1]
					: matrix[order[seq - 1] + 1][order[seq] + 1];
			eta = eta.plusMinutes(Math.round(segmentKm / AVG_SPEED_KMH * 60) + SERVICE_MINUTES);
			
			LgtRouteStop stop = new LgtRouteStop();
			stop.setPlanId(plan.getId());
			stop.setSeq(seq + 1);
			stop.setOrderId(item.orderId());
			stop.setAddress(item.address());
			stop.setLongitude(item.longitude());
			stop.setLatitude(item.latitude());
			stop.setDistance(GeoUtils.round(segmentKm));
			stop.setEta(eta);
			stop.setStatus(RouteStopStatus.PENDING.getCode());
			lgtRouteStopMapper.insert(stop);
		}
		
		return plan.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void assign(AssignRouteDTO assignRouteDTO) {
		LgtRoutePlan plan = getExisting(assignRouteDTO.planId());
		if (plan.getStatus() != RoutePlanStatus.GENERATED.getCode()) {
			throw new ServiceException("方案已开始配送或已终结，不能改派");
		}
		
		checkVehicle(assignRouteDTO.vehicleId(), plan.getTotalWeight());
		checkRiderFree(assignRouteDTO.riderId());
		
		LambdaUpdateWrapper<LgtRoutePlan> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(LgtRoutePlan::getId, plan.getId())
				.eq(LgtRoutePlan::getStatus, RoutePlanStatus.GENERATED.getCode())
				.set(assignRouteDTO.riderId() != null, LgtRoutePlan::getRiderId, assignRouteDTO.riderId())
				.set(assignRouteDTO.vehicleId() != null, LgtRoutePlan::getVehicleId, assignRouteDTO.vehicleId());
		
		if (lgtRoutePlanMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("方案状态已被其他操作变更，请刷新后重试");
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void reorderStops(ReorderStopsDTO reorderStopsDTO) {
		LgtRoutePlan plan = getExisting(reorderStopsDTO.planId());
		if (plan.getStatus() != RoutePlanStatus.GENERATED.getCode()) {
			throw new ServiceException("方案已开始配送或已终结，不能重排途经点");
		}
		
		List<LgtRouteStop> stops = selectStops(plan.getId());
		Map<Long, LgtRouteStop> stopById = stops.stream()
				.collect(Collectors.toMap(LgtRouteStop::getId, stop -> stop));
		
		//传入的顺序必须恰好覆盖该方案的全部途经点
		if (reorderStopsDTO.stopIds().size() != stops.size() || !stopById.keySet().containsAll(reorderStopsDTO.stopIds())) {
			throw new ServiceException("途经点顺序列表与方案不匹配");
		}
		
		double prevLng = reorderStopsDTO.warehouseLng().doubleValue();
		double prevLat = reorderStopsDTO.warehouseLat().doubleValue();
		LocalDateTime eta = LocalDateTime.now();
		double totalKm = 0;
		
		for (int seq = 0; seq < reorderStopsDTO.stopIds().size(); seq++) {
			LgtRouteStop stop = stopById.get(reorderStopsDTO.stopIds().get(seq));
			double segmentKm = GeoUtils.distanceKm(prevLng, prevLat,
					stop.getLongitude().doubleValue(), stop.getLatitude().doubleValue());
			totalKm += segmentKm;
			eta = eta.plusMinutes(Math.round(segmentKm / AVG_SPEED_KMH * 60) + SERVICE_MINUTES);
			
			stop.setSeq(seq + 1);
			stop.setDistance(GeoUtils.round(segmentKm));
			stop.setEta(eta);
			lgtRouteStopMapper.updateById(stop);
			
			prevLng = stop.getLongitude().doubleValue();
			prevLat = stop.getLatitude().doubleValue();
		}
		
		//闭环：返回仓库的里程也计入总里程
		totalKm += GeoUtils.distanceKm(prevLng, prevLat,
				reorderStopsDTO.warehouseLng().doubleValue(), reorderStopsDTO.warehouseLat().doubleValue());
		
		plan.setTotalDistance(GeoUtils.round(totalKm));
		plan.setTotalDuration(estimateMinutes(totalKm, stops.size()));
		lgtRoutePlanMapper.updateById(plan);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void start(Long planId) {
		LgtRoutePlan plan = getExisting(planId);
		
		if (plan.getRiderId() == null) {
			throw new ServiceException("请先指派骑手再发车");
		}
		if (plan.getStatus() != RoutePlanStatus.GENERATED.getCode()) {
			throw new ServiceException("只有未发车的方案可以发车，当前状态["
					+ RoutePlanStatus.of(plan.getStatus()).getDesc() + "]");
		}
		
		//CAS：已生成 → 配送中
		LambdaUpdateWrapper<LgtRoutePlan> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(LgtRoutePlan::getId, plan.getId())
				.eq(LgtRoutePlan::getStatus, RoutePlanStatus.GENERATED.getCode())
				.set(LgtRoutePlan::getStatus, RoutePlanStatus.DELIVERING.getCode())
				.set(LgtRoutePlan::getStartedAt, LocalDateTime.now());
		if (lgtRoutePlanMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("方案状态已被其他操作变更，请刷新后重试");
		}
		
		//骑手置为配送中
		LgtRider rider = lgtRiderMapper.selectById(plan.getRiderId());
		if (rider != null) {
			rider.setWorkStatus(RiderWorkStatus.DELIVERING.getCode());
			lgtRiderMapper.updateById(rider);
		}
		
		//联动订单服务：各途经点订单的包裹 出库→运输（轨迹由 order 侧统一上报）
		for (LgtRouteStop stop : selectStops(plan.getId())) {
			advanceOrderParcels(stop.getOrderId(), "OUTBOUND");
			advanceOrderParcels(stop.getOrderId(), "TRANSPORT");
		}
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void cancel(Long planId) {
		LgtRoutePlan plan = getExisting(planId);
		if (plan.getStatus() != RoutePlanStatus.GENERATED.getCode()) {
			throw new ServiceException("只有未发车的方案可以取消");
		}
		
		LambdaUpdateWrapper<LgtRoutePlan> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(LgtRoutePlan::getId, plan.getId())
				.eq(LgtRoutePlan::getStatus, RoutePlanStatus.GENERATED.getCode())
				.set(LgtRoutePlan::getStatus, RoutePlanStatus.CANCELED.getCode());
		if (lgtRoutePlanMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("方案状态已被其他操作变更，请刷新后重试");
		}
	}
	
	@Override
	public PageResult<RoutePlanVO> getPlanPage(Integer number, Integer limit, QueryRoutePlanDTO condition) {
		LambdaQueryWrapper<LgtRoutePlan> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.planNo()), LgtRoutePlan::getPlanNo, condition.planNo())
				.eq(condition.warehouseId() != null, LgtRoutePlan::getWarehouseId, condition.warehouseId())
				.eq(condition.riderId() != null, LgtRoutePlan::getRiderId, condition.riderId())
				.eq(condition.status() != null, LgtRoutePlan::getStatus, condition.status())
				.ge(condition.beginTime() != null, LgtRoutePlan::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, LgtRoutePlan::getCreateTime, condition.endTime())
				.orderByDesc(LgtRoutePlan::getId);
		
		Page<LgtRoutePlan> page = lgtRoutePlanMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public RoutePlanDetailsVO getPlanDetails(Long id) {
		LgtRoutePlan plan = getExisting(id);
		
		RoutePlanVO base = toVOList(List.of(plan)).get(0);
		RoutePlanDetailsVO details = BeanUtil.copyProperties(base, RoutePlanDetailsVO.class);
		details.setStops(listStopVOs(id));
		return details;
	}
	
	/**
	 * 联动订单服务推进包裹状态；订单服务不可用或包裹状态不满足前置条件时降级为日志
	 */
	private void advanceOrderParcels(Long orderId, String action) {
		try {
			FeignResult<List<OrderParcelClient.ParcelBrief>> listResult = orderParcelClient.listByOrder(orderId);
			if (listResult == null || !listResult.isSuccess() || listResult.data() == null) {
				log.warn("查询订单包裹失败，跳过状态联动：orderId={}，action={}", orderId, action);
				return;
			}
			for (OrderParcelClient.ParcelBrief parcel : listResult.data()) {
				try {
					orderParcelClient.advance(new OrderParcelClient.ParcelAdvanceRequest(
							parcel.parcelId(), action, null, null));
				} catch (Exception e) {
					log.warn("包裹状态联动失败（状态不满足或服务不可用）：parcelId={}，action={}", parcel.parcelId(), action);
				}
			}
		} catch (Exception e) {
			log.warn("订单包裹状态联动失败（order服务不可用）：orderId={}，action={}", orderId, action, e);
		}
	}
	
	private double[][] buildDistanceMatrix(RoutePlanCreateDTO dto, List<RouteStopItemDTO> items) {
		int n = items.size();
		double[][] matrix = new double[n + 1][n + 1];
		
		double depotLng = dto.warehouseLng().doubleValue();
		double depotLat = dto.warehouseLat().doubleValue();
		
		for (int i = 0; i < n; i++) {
			RouteStopItemDTO a = items.get(i);
			matrix[0][i + 1] = matrix[i + 1][0] = GeoUtils.distanceKm(depotLng, depotLat,
					a.longitude().doubleValue(), a.latitude().doubleValue());
			
			for (int j = i + 1; j < n; j++) {
				RouteStopItemDTO b = items.get(j);
				matrix[i + 1][j + 1] = matrix[j + 1][i + 1] = GeoUtils.distanceKm(
						a.longitude().doubleValue(), a.latitude().doubleValue(),
						b.longitude().doubleValue(), b.latitude().doubleValue());
			}
		}
		return matrix;
	}
	
	private RouteOptimizer optimizerFor(String algorithm) {
		return routeOptimizers.stream()
				.filter(optimizer -> optimizer.algorithm().equals(algorithm))
				.findFirst()
				.orElseThrow(() -> new ServiceException("算法未注册：" + algorithm));
	}
	
	private int estimateMinutes(double totalKm, int stopCount) {
		return (int) Math.round(totalKm / AVG_SPEED_KMH * 60) + stopCount * SERVICE_MINUTES;
	}
	
	private void checkVehicle(Long vehicleId, BigDecimal totalWeight) {
		if (vehicleId == null) {
			return;
		}
		LgtVehicle vehicle = lgtVehicleMapper.selectById(vehicleId);
		if (vehicle == null) {
			throw new ServiceException("指派车辆不存在或者已被删除");
		}
		if (vehicle.getStatus() != 1) {
			throw new ServiceException("车辆 " + vehicle.getPlateNo() + " 已停用");
		}
		//载重校验（任务书 2.7-(2)：结合车辆载重分配配送任务）
		if (totalWeight != null && totalWeight.compareTo(vehicle.getMaxLoad()) > 0) {
			throw new ServiceException("载货总重 " + totalWeight + "kg 超出车辆最大载重 " + vehicle.getMaxLoad() + "kg");
		}
	}
	
	private void checkRiderFree(Long riderId) {
		if (riderId == null) {
			return;
		}
		LgtRider rider = lgtRiderMapper.selectById(riderId);
		if (rider == null) {
			throw new ServiceException("指派骑手不存在或者已被删除");
		}
		if (rider.getWorkStatus() != RiderWorkStatus.FREE.getCode()) {
			throw new ServiceException("骑手 " + rider.getRiderName() + " 当前状态为["
					+ RiderWorkStatus.of(rider.getWorkStatus()).getDesc() + "]，不可指派");
		}
	}
	
	private LgtRoutePlan getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("方案id不能为空");
		}
		LgtRoutePlan plan = lgtRoutePlanMapper.selectById(id);
		if (plan == null) {
			throw new ServiceException("配送方案不存在");
		}
		return plan;
	}
	
	private List<LgtRouteStop> selectStops(Long planId) {
		LambdaQueryWrapper<LgtRouteStop> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(LgtRouteStop::getPlanId, planId).orderByAsc(LgtRouteStop::getSeq);
		return lgtRouteStopMapper.selectList(queryWrapper);
	}
	
	private List<RouteStopVO> listStopVOs(Long planId) {
		return selectStops(planId).stream().map(stop -> {
			RouteStopVO vo = BeanUtil.copyProperties(stop, RouteStopVO.class);
			vo.setStatusDesc(RouteStopStatus.of(stop.getStatus()).getDesc());
			return vo;
		}).toList();
	}
	
	private List<RoutePlanVO> toVOList(List<LgtRoutePlan> list) {
		if (list.isEmpty()) {
			return List.of();
		}
		
		//批量解析骑手名/车牌/途经点数，避免逐行查询
		Set<Long> planIds = list.stream().map(LgtRoutePlan::getId).collect(Collectors.toSet());
		Set<Long> riderIds = list.stream().map(LgtRoutePlan::getRiderId)
				.filter(Objects::nonNull).collect(Collectors.toSet());
		Set<Long> vehicleIds = list.stream().map(LgtRoutePlan::getVehicleId)
				.filter(Objects::nonNull).collect(Collectors.toSet());
		
		Map<Long, String> riderNames = riderIds.isEmpty() ? Map.of()
				: lgtRiderMapper.selectByIds(riderIds).stream()
					.collect(Collectors.toMap(LgtRider::getId, LgtRider::getRiderName));
		Map<Long, String> plateNos = vehicleIds.isEmpty() ? Map.of()
				: lgtVehicleMapper.selectByIds(vehicleIds).stream()
					.collect(Collectors.toMap(LgtVehicle::getId, LgtVehicle::getPlateNo));
		
		LambdaQueryWrapper<LgtRouteStop> stopWrapper = new LambdaQueryWrapper<>();
		stopWrapper.in(LgtRouteStop::getPlanId, planIds);
		Map<Long, Long> stopCounts = lgtRouteStopMapper.selectList(stopWrapper).stream()
				.collect(Collectors.groupingBy(LgtRouteStop::getPlanId, Collectors.counting()));
		
		List<RoutePlanVO> result = new ArrayList<>(list.size());
		for (LgtRoutePlan plan : list) {
			RoutePlanVO vo = BeanUtil.copyProperties(plan, RoutePlanVO.class);
			vo.setStatusDesc(RoutePlanStatus.of(plan.getStatus()).getDesc());
			vo.setRiderName(plan.getRiderId() == null ? null : riderNames.get(plan.getRiderId()));
			vo.setVehiclePlateNo(plan.getVehicleId() == null ? null : plateNos.get(plan.getVehicleId()));
			vo.setStopCount(stopCounts.getOrDefault(plan.getId(), 0L));
			result.add(vo);
		}
		return result;
	}
}
