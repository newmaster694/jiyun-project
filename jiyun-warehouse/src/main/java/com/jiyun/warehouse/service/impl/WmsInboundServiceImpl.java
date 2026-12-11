package com.jiyun.warehouse.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.warehouse.dao.WmsInboundRecordMapper;
import com.jiyun.warehouse.domain.dto.InboundMatchDTO;
import com.jiyun.warehouse.domain.dto.InboundReportDTO;
import com.jiyun.warehouse.domain.dto.QueryInboundDTO;
import com.jiyun.warehouse.domain.entity.InboundRecord;
import com.jiyun.warehouse.domain.enums.InboundMatchStatus;
import com.jiyun.warehouse.domain.vo.InboundRecordVO;
import com.jiyun.warehouse.feign.FeignResult;
import com.jiyun.warehouse.feign.OrderParcelClient;
import com.jiyun.warehouse.service.DeviceWarehouseResolver;
import com.jiyun.warehouse.service.IWmsInboundService;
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
public class WmsInboundServiceImpl implements IWmsInboundService {
	
	/**
	 * 重量偏差告警阈值%（任务书 2.2-(3)：偏差超过5%标记异常）
	 */
	private static final BigDecimal DEVIATION_THRESHOLD = new BigDecimal("5");
	
	private final WmsInboundRecordMapper wmsInboundRecordMapper;
	
	private final OrderParcelClient orderParcelClient;
	
	private final DeviceWarehouseResolver deviceWarehouseResolver;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public Long report(InboundReportDTO inboundReportDTO) {
		InboundRecord record = BeanUtil.copyProperties(inboundReportDTO, InboundRecord.class);
		record.setDeviceTime(inboundReportDTO.deviceTime() == null ? LocalDateTime.now() : inboundReportDTO.deviceTime());
		// 设备上报是无登录态的系统写入，仓库归属只能按设备反查 iot 得到
		record.setWarehouseId(deviceWarehouseResolver.resolve(record.getDeviceId()));
		
		Long parcelId = inboundReportDTO.parcelId();
		Long orderId = inboundReportDTO.orderId();
		BigDecimal declaredWeight = inboundReportDTO.declaredWeight();
		
		//设备端未带包裹信息时，按 RFID 到订单服务自动匹配（任务书 2.2-(2)）
		if (parcelId == null) {
			OrderParcelClient.ParcelMatchResult matched = tryMatchByRfid(inboundReportDTO.rfidTag());
			if (matched != null) {
				parcelId = matched.parcelId();
				orderId = matched.orderId();
				declaredWeight = matched.declaredWeight();
			}
		}
		
		if (parcelId != null) {
			applyMatchResult(record, parcelId, orderId, declaredWeight);
		} else {
			//自动匹配未命中，置为未匹配等待人工处理
			record.setMatchStatus(InboundMatchStatus.UNMATCHED.getCode());
		}
		
		wmsInboundRecordMapper.insert(record);
		
		//匹配成功后把实测重量回写订单服务（偏差计算、异常标记、包裹状态推进）
		if (record.getParcelId() != null) {
			syncParcelWeigh(record.getParcelId(), record.getWeight());
		}
		return record.getId();
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void manualMatch(Long id, InboundMatchDTO inboundMatchDTO) {
		InboundRecord record = getExisting(id);
		
		if (record.getMatchStatus() == InboundMatchStatus.MATCHED.getCode()) {
			throw new ServiceException("该记录已匹配成功，不允许重复匹配");
		}
		
		if (inboundMatchDTO.parcelId() == null) {
			//人工确认系统内无此标签
			record.setMatchStatus(InboundMatchStatus.TAG_NOT_FOUND.getCode());
			record.setParcelId(null);
			record.setOrderId(null);
			record.setWeightDeviation(null);
		} else {
			applyMatchResult(record, inboundMatchDTO.parcelId(), inboundMatchDTO.orderId(),
					inboundMatchDTO.declaredWeight());
		}
		
		wmsInboundRecordMapper.updateById(record);
		
		//人工匹配成功后同样回写实测重量到订单服务
		if (record.getParcelId() != null) {
			syncParcelWeigh(record.getParcelId(), record.getWeight());
		}
	}
	
	/**
	 * 按 RFID 到订单服务自动匹配包裹；订单服务不可用时降级为未匹配，不阻断上报落库
	 */
	private OrderParcelClient.ParcelMatchResult tryMatchByRfid(String rfidTag) {
		try {
			FeignResult<OrderParcelClient.ParcelMatchResult> result = orderParcelClient.matchByRfid(rfidTag);
			if (result != null && result.isSuccess()) {
				return result.data();
			}
			log.warn("RFID自动匹配包裹返回异常：rfidTag={}，响应={}", rfidTag, result);
		} catch (Exception e) {
			log.warn("RFID自动匹配包裹失败（order服务不可用），转人工匹配：rfidTag={}", rfidTag, e);
		}
		return null;
	}
	
	/**
	 * 实测重量回写订单服务；失败不阻断质检记录落库
	 */
	private void syncParcelWeigh(Long parcelId, BigDecimal actualWeight) {
		try {
			orderParcelClient.weighResult(new OrderParcelClient.ParcelWeighRequest(parcelId, actualWeight, null));
		} catch (Exception e) {
			log.warn("称重回写订单服务失败：parcelId={}", parcelId, e);
		}
	}
	
	@Override
	public PageResult<InboundRecordVO> getInboundPage(Integer number, Integer limit, QueryInboundDTO condition) {
		LambdaQueryWrapper<InboundRecord> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.like(StrUtil.isNotBlank(condition.rfidTag()), InboundRecord::getRfidTag, condition.rfidTag())
				.eq(condition.matchStatus() != null, InboundRecord::getMatchStatus, condition.matchStatus())
				.eq(condition.deviceId() != null, InboundRecord::getDeviceId, condition.deviceId())
				.eq(condition.parcelId() != null, InboundRecord::getParcelId, condition.parcelId())
				.ge(condition.beginTime() != null, InboundRecord::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, InboundRecord::getCreateTime, condition.endTime())
				.orderByDesc(InboundRecord::getId);
		
		Page<InboundRecord> page = wmsInboundRecordMapper.selectPage(new Page<>(number, limit), queryWrapper);
		
		List<InboundRecordVO> records = page.getRecords().stream().map(this::toVO).toList();
		return new PageResult<>(records, page.getTotal());
	}
	
	@Override
	public InboundRecordVO getInboundDetails(Long id) {
		return toVO(getExisting(id));
	}
	
	/**
	 * 计算重量偏差并判定匹配状态：|偏差| > 5% 为重量异常，否则匹配成功
	 */
	private void applyMatchResult(InboundRecord record, Long parcelId, Long orderId, BigDecimal declaredWeight) {
		record.setParcelId(parcelId);
		record.setOrderId(orderId);
		
		if (declaredWeight == null || declaredWeight.compareTo(BigDecimal.ZERO) <= 0) {
			//没有申报重量无法校验偏差，直接视为匹配成功
			record.setWeightDeviation(null);
			record.setMatchStatus(InboundMatchStatus.MATCHED.getCode());
			return;
		}
		
		BigDecimal deviation = record.getWeight().subtract(declaredWeight)
				.divide(declaredWeight, 4, RoundingMode.HALF_UP)
				.multiply(BigDecimal.valueOf(100))
				.setScale(2, RoundingMode.HALF_UP);
		record.setWeightDeviation(deviation);
		
		boolean abnormal = deviation.abs().compareTo(DEVIATION_THRESHOLD) > 0;
		record.setMatchStatus(abnormal
				? InboundMatchStatus.WEIGHT_ABNORMAL.getCode()
				: InboundMatchStatus.MATCHED.getCode());
	}
	
	private InboundRecord getExisting(Long id) {
		InboundRecord record = wmsInboundRecordMapper.selectById(id);
		if (record == null) {
			throw new ServiceException("入库质检记录不存在");
		}
		return record;
	}
	
	private InboundRecordVO toVO(InboundRecord record) {
		InboundRecordVO vo = BeanUtil.copyProperties(record, InboundRecordVO.class);
		vo.setMatchStatusDesc(InboundMatchStatus.of(record.getMatchStatus()).getDesc());
		return vo;
	}
}
