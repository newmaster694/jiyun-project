package com.jiyun.order.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.StpKit;
import com.jiyun.order.dao.OmsParcelMapper;
import com.jiyun.order.dao.OrderMapper;
import com.jiyun.order.domain.dto.ParcelAdvanceDTO;
import com.jiyun.order.domain.dto.ParcelBindRfidDTO;
import com.jiyun.order.domain.dto.ParcelDTO;
import com.jiyun.order.domain.dto.ParcelWeighDTO;
import com.jiyun.order.domain.dto.QueryParcelDTO;
import com.jiyun.order.domain.entity.Parcel;
import com.jiyun.order.domain.entity.Order;
import com.jiyun.order.domain.enums.OrderStatus;
import com.jiyun.order.domain.enums.ParcelAction;
import com.jiyun.order.domain.enums.ParcelStatus;
import com.jiyun.order.domain.vo.ParcelBriefVO;
import com.jiyun.order.domain.vo.ParcelMatchVO;
import com.jiyun.order.domain.vo.ParcelVO;
import com.jiyun.order.feign.LogisticsTrackClient;
import com.jiyun.order.service.IParcelService;
import com.jiyun.order.service.OrderStatusSyncer;
import com.jiyun.order.utils.RedisSeqNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class ParcelServiceImpl implements IParcelService {
	
	/**
	 * 重量偏差告警阈值%（任务书 2.2-(3)：偏差超过5%标记异常）
	 */
	private static final BigDecimal DEVIATION_THRESHOLD = new BigDecimal("5");
	
	private final OmsParcelMapper omsParcelMapper;
	private final OrderMapper orderMapper;
	private final RedisSeqNoGenerator redisSeqNoGenerator;
	private final OrderStatusSyncer orderStatusSyncer;
	private final LogisticsTrackClient logisticsTrackClient;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long createParcel(ParcelDTO parcelDTO) {
		Order order = getExistingOrder(parcelDTO.orderId());
		if (OrderStatus.of(order.getStatus()).isFinal()) {
			throw new ServiceException("订单已签收或已取消，不能再添加包裹");
		}
		checkRfidUnique(parcelDTO.rfidTag(), null);
		
		Parcel parcel = BeanUtil.copyProperties(parcelDTO, Parcel.class);
		parcel.setId(null);
		parcel.setParcelNo(redisSeqNoGenerator.next("PK"));
		parcel.setStatus(ParcelStatus.PENDING_INBOUND.getCode());
		parcel.setWeightAbnormal(false);
		// 包裹的仓库归属跟随订单，不能由前端传，否则能伪造出跨仓库可见的行
		parcel.setWarehouseId(order.getWarehouseId());
		parcel.setDeleted(false);
		
		omsParcelMapper.insert(parcel);
		return parcel.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void updateParcel(ParcelDTO parcelDTO) {
		Parcel parcel = getExisting(parcelDTO.id());
		if (parcel.getStatus() != ParcelStatus.PENDING_INBOUND.getCode()) {
			throw new ServiceException("包裹已进入仓内流程，基础资料不可修改");
		}
		checkRfidUnique(parcelDTO.rfidTag(), parcel.getId());
		
		Parcel update = BeanUtil.copyProperties(parcelDTO, Parcel.class);
		omsParcelMapper.updateById(update);
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void bindRfid(ParcelBindRfidDTO parcelBindRfidDTO) {
		Parcel parcel = getExisting(parcelBindRfidDTO.parcelId());
		checkRfidUnique(parcelBindRfidDTO.rfidTag(), parcel.getId());
		
		parcel.setRfidTag(parcelBindRfidDTO.rfidTag());
		omsParcelMapper.updateById(parcel);
	}
	
	@Override
	public PageResult<ParcelVO> getParcelPage(Integer number, Integer limit, QueryParcelDTO condition) {
		LambdaQueryWrapper<Parcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.parcelNo()), Parcel::getParcelNo, condition.parcelNo())
				.eq(condition.orderId() != null, Parcel::getOrderId, condition.orderId())
				.eq(StrUtil.isNotBlank(condition.rfidTag()), Parcel::getRfidTag, condition.rfidTag())
				.eq(condition.status() != null, Parcel::getStatus, condition.status())
				.eq(StrUtil.isNotBlank(condition.category()), Parcel::getCategory, condition.category())
				.eq(condition.weightAbnormal() != null, Parcel::getWeightAbnormal, condition.weightAbnormal())
				.orderByDesc(Parcel::getId);
		
		Page<Parcel> page = omsParcelMapper.selectPage(new Page<>(number, limit), queryWrapper);
		
		List<ParcelVO> records = page.getRecords().stream().map(this::toVO).toList();
		return new PageResult<>(records, page.getTotal());
	}
	
	@Override
	public ParcelVO getParcelDetails(Long id) {
		return toVO(getExisting(id));
	}
	
	@Override
	public List<ParcelVO> listByOrder(Long orderId) {
		LambdaQueryWrapper<Parcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Parcel::getOrderId, orderId).orderByAsc(Parcel::getId);
		return omsParcelMapper.selectList(queryWrapper).stream().map(this::toVO).toList();
	}
	
	@Override
	public ParcelMatchVO matchByRfid(String rfidTag) {
		if (StrUtil.isBlank(rfidTag)) {
			return null;
		}
		
		LambdaQueryWrapper<Parcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Parcel::getRfidTag, rfidTag);
		Parcel parcel = omsParcelMapper.selectOne(queryWrapper);
		
		if (parcel == null) {
			return null;
		}
		return new ParcelMatchVO(parcel.getId(), parcel.getOrderId(), parcel.getParcelNo(),
				parcel.getRfidTag(), parcel.getDeclaredWeight(), parcel.getStatus());
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void weighResult(ParcelWeighDTO parcelWeighDTO) {
		Parcel parcel = getExisting(parcelWeighDTO.parcelId());
		
		//计算与申报重量的偏差（任务书 2.2-(3)）
		BigDecimal deviation = null;
		boolean abnormal = false;
		if (parcel.getDeclaredWeight() != null && parcel.getDeclaredWeight().compareTo(BigDecimal.ZERO) > 0) {
			deviation = parcelWeighDTO.actualWeight().subtract(parcel.getDeclaredWeight())
					.divide(parcel.getDeclaredWeight(), 4, RoundingMode.HALF_UP)
					.multiply(BigDecimal.valueOf(100))
					.setScale(2, RoundingMode.HALF_UP);
			abnormal = deviation.abs().compareTo(DEVIATION_THRESHOLD) > 0;
		}
		
		LambdaUpdateWrapper<Parcel> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(Parcel::getId, parcel.getId())
				.set(Parcel::getActualWeight, parcelWeighDTO.actualWeight())
				.set(Parcel::getWeightDeviation, deviation)
				.set(Parcel::getWeightAbnormal, abnormal);
		if (parcelWeighDTO.locationId() != null) {
			updateWrapper.set(Parcel::getLocationId, parcelWeighDTO.locationId());
		}
		
		ParcelStatus current = ParcelStatus.of(parcel.getStatus());
		if (ParcelAction.WEIGH.canTransition(current)) {
			//首次称重：CAS 推进到"称重完成"
			updateWrapper.eq(Parcel::getStatus, current.getCode())
					.set(Parcel::getStatus, ParcelAction.WEIGH.getTo().getCode());
			if (omsParcelMapper.update(null, updateWrapper) == 0) {
				throw new ServiceException("包裹状态已被其他操作变更，请刷新后重试");
			}
		} else {
			//重复称重：仅覆盖称重数据，不变更状态
			omsParcelMapper.update(null, updateWrapper);
		}
		
		orderStatusSyncer.syncFromParcels(parcel.getOrderId());
		reportTrack(parcel, "WEIGH", "称重质检：实测 " + parcelWeighDTO.actualWeight() + "kg"
				+ (abnormal ? "，偏差 " + deviation + "% 超过阈值" : ""));
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void advance(ParcelAdvanceDTO parcelAdvanceDTO) {
		Parcel parcel = getExisting(parcelAdvanceDTO.parcelId());
		
		ParcelAction action = ParcelAction.of(parcelAdvanceDTO.action());
		ParcelStatus current = ParcelStatus.of(parcel.getStatus());
		ParcelStatus target = action.transition(current);
		
		LambdaUpdateWrapper<Parcel> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(Parcel::getId, parcel.getId())
				.eq(Parcel::getStatus, current.getCode())
				.set(Parcel::getStatus, target.getCode());
		if (parcelAdvanceDTO.locationId() != null) {
			updateWrapper.set(Parcel::getLocationId, parcelAdvanceDTO.locationId());
		}
		if (parcelAdvanceDTO.sortChannel() != null) {
			updateWrapper.set(Parcel::getSortChannel, parcelAdvanceDTO.sortChannel());
		}
		
		if (omsParcelMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("包裹状态已被其他操作变更，请刷新后重试");
		}
		
		orderStatusSyncer.syncFromParcels(parcel.getOrderId());
		reportTrack(parcel, trackNodeOf(action),
				action.getDesc() + "：" + current.getDesc() + " → " + target.getDesc());
	}
	
	/**
	 * 包裹流转到物流轨迹节点的映射（任务书 2.5-(1)：入库→称重→分拣→出库→运输→签收）
	 */
	private String trackNodeOf(ParcelAction action) {
		return switch (action) {
			case INBOUND -> "INBOUND";
			case WEIGH -> "WEIGH";
			case TO_SORT, SORT_START, SORT_DONE -> "SORT";
			case OUTBOUND -> "OUTBOUND";
			case TRANSPORT -> "TRANSPORT";
			case SIGN -> "SIGN";
		};
	}
	
	/**
	 * 向 logistics 服务上报轨迹节点；logistics 不可用时降级为日志，不阻断状态流转
	 */
	private void reportTrack(Parcel parcel, String node, String nodeDesc) {
		try {
			logisticsTrackClient.report(new LogisticsTrackClient.TrackReportRequest(
					parcel.getId(), parcel.getOrderId(), node, nodeDesc,
					null, null, currentUserId(), null, null, LocalDateTime.now()));
		} catch (Exception e) {
			log.warn("物流轨迹上报失败（logistics服务不可用）：parcelId={}，node={}", parcel.getId(), node, e);
		}
	}
	
	private Long currentUserId() {
		try {
			return StpKit.SYS_USER.isLogin() ? StpKit.SYS_USER.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	private Parcel getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("包裹id不能为空");
		}
		Parcel parcel = omsParcelMapper.selectById(id);
		if (parcel == null) {
			throw new ServiceException("包裹不存在或者已被删除");
		}
		return parcel;
	}
	
	private Order getExistingOrder(Long orderId) {
		if (orderId == null) {
			throw new ServiceException("订单id不能为空");
		}
		Order order = orderMapper.selectById(orderId);
		if (order == null) {
			throw new ServiceException("所属订单不存在或者已被删除");
		}
		return order;
	}
	
	/**
	 * RFID 标签全局唯一（表上有 uk_rfid 唯一键，提前拦截给出友好提示）
	 */
	private void checkRfidUnique(String rfidTag, Long excludeId) {
		if (StrUtil.isBlank(rfidTag)) {
			return;
		}
		LambdaQueryWrapper<Parcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(Parcel::getRfidTag, rfidTag)
				.ne(excludeId != null, Parcel::getId, excludeId);
		if (omsParcelMapper.exists(queryWrapper)) {
			throw new ServiceException("RFID标签已被其他包裹绑定：" + rfidTag);
		}
	}
	
	private ParcelVO toVO(Parcel parcel) {
		ParcelVO vo = BeanUtil.copyProperties(parcel, ParcelVO.class);
		vo.setStatusDesc(ParcelStatus.of(parcel.getStatus()).getDesc());
		return vo;
	}
	
	@Override
	public List<ParcelBriefVO> listBrief(List<Long> ids) {
		LambdaQueryWrapper<Parcel> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.in(Parcel::getId, ids)
				.select(Parcel::getId, Parcel::getParcelNo, Parcel::getOrderId, Parcel::getGoodsName);
		
		return omsParcelMapper.selectList(queryWrapper).stream()
				.map(item -> new ParcelBriefVO(item.getId(), item.getParcelNo(), item.getOrderId(), item.getGoodsName()))
				.toList();
	}
}
