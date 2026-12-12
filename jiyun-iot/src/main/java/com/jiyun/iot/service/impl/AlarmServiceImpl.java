package com.jiyun.iot.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.PageResult;
import com.jiyun.common.security.StpKit;
import com.jiyun.iot.dao.AlarmRecordMapper;
import com.jiyun.iot.dao.AlarmRuleMapper;
import com.jiyun.iot.dao.IotDeviceMapper;
import com.jiyun.iot.domain.dto.AlarmHandleDTO;
import com.jiyun.iot.domain.dto.QueryAlarmRecordDTO;
import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.domain.entity.IotDevice;
import com.jiyun.iot.domain.enums.AlarmLevel;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.domain.enums.AlarmStatus;
import com.jiyun.iot.domain.enums.ControlType;
import com.jiyun.iot.domain.vo.AlarmRecordVO;
import com.jiyun.iot.feign.AdminWorkOrderClient;
import com.jiyun.iot.feign.dto.FeignResult;
import com.jiyun.iot.feign.dto.TriggerWorkOrderRequest;
import com.jiyun.iot.service.IAlarmNotifyService;
import com.jiyun.iot.service.IAlarmService;
import com.jiyun.iot.service.IIotEnvControlService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class AlarmServiceImpl implements IAlarmService {
	
	private final AlarmRecordMapper alarmRecordMapper;
	private final AlarmRuleMapper alarmRuleMapper;
	private final IotDeviceMapper iotDeviceMapper;
	private final IAlarmNotifyService alarmNotifyService;
	private final IIotEnvControlService envControlService;
	private final AdminWorkOrderClient adminWorkOrderClient;
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public AlarmRecord raise(AlarmRule rule, BigDecimal metricValue, Long deviceId, Long warehouseId, Long bizId) {
		AlarmRecord record = new AlarmRecord();
		record.setRuleId(rule.getId());
		record.setAlarmLevel(rule.getAlarmLevel());
		record.setSourceType(rule.getSourceType());
		record.setDeviceId(deviceId);
		record.setWarehouseId(warehouseId);
		record.setBizId(bizId);
		record.setAlarmContent(buildContent(rule, metricValue));
		record.setMetricValue(metricValue);
		record.setStatus(AlarmStatus.PENDING.getCode());
		alarmRecordMapper.insert(record);
		
		//环境类温度告警联动开排风扇（任务书 2.1-(3)）；烟雾声光报警由 BUZZER 通知渠道下发
		if (rule.getSourceType() == AlarmSourceType.ENV.getCode() && "temperature".equals(rule.getMetric())) {
			envControlService.executeControl(deviceId, bizId, ControlType.FAN_ON, record.getAlarmContent());
		}
		
		//多渠道通知（任务书 2.6-(4)）
		alarmNotifyService.dispatch(record, rule);
		
		//紧急告警升级为异常工单（任务书 2.8-(1)），admin 服务不可用时不阻断告警主流程
		if (rule.getAlarmLevel() == AlarmLevel.URGENT.getCode()) {
			escalateToWorkOrder(record, rule, metricValue);
		}
		return record;
	}
	
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void handle(AlarmHandleDTO alarmHandleDTO) {
		AlarmRecord record = getExisting(alarmHandleDTO.alarmId());
		
		AlarmStatus current = AlarmStatus.of(record.getStatus());
		AlarmStatus target = AlarmStatus.of(alarmHandleDTO.status());
		current.checkTransition(target);
		
		//CAS 更新防并发重复处理
		LambdaUpdateWrapper<AlarmRecord> updateWrapper = new LambdaUpdateWrapper<>();
		updateWrapper.eq(AlarmRecord::getId, record.getId())
				.eq(AlarmRecord::getStatus, current.getCode())
				.set(AlarmRecord::getStatus, target.getCode())
				.set(AlarmRecord::getHandledUserId, currentUserId())
				.set(AlarmRecord::getHandledAt, LocalDateTime.now())
				.set(AlarmRecord::getHandleRemark, alarmHandleDTO.remark());
		
		if (alarmRecordMapper.update(null, updateWrapper) == 0) {
			throw new ServiceException("告警状态已被其他操作变更，请刷新后重试");
		}
		
		//环境告警处理完成后自动下发解除报警
		if (target == AlarmStatus.HANDLED
				&& record.getSourceType() == AlarmSourceType.ENV.getCode()
				&& record.getDeviceId() != null) {
			envControlService.executeControl(record.getDeviceId(), null, ControlType.ALARM_OFF, "告警已处理，解除现场报警");
		}
	}
	
	@Override
	public PageResult<AlarmRecordVO> getAlarmPage(Integer number, Integer limit, QueryAlarmRecordDTO condition) {
		LambdaQueryWrapper<AlarmRecord> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper
				.eq(condition.sourceType() != null, AlarmRecord::getSourceType, condition.sourceType())
				.eq(condition.alarmLevel() != null, AlarmRecord::getAlarmLevel, condition.alarmLevel())
				.eq(condition.status() != null, AlarmRecord::getStatus, condition.status())
				.eq(condition.deviceId() != null, AlarmRecord::getDeviceId, condition.deviceId())
				.eq(condition.warehouseId() != null, AlarmRecord::getWarehouseId, condition.warehouseId())
				.ge(condition.beginTime() != null, AlarmRecord::getCreateTime, condition.beginTime())
				.le(condition.endTime() != null, AlarmRecord::getCreateTime, condition.endTime())
				.orderByDesc(AlarmRecord::getId);
		
		Page<AlarmRecord> page = alarmRecordMapper.selectPage(new Page<>(number, limit), queryWrapper);
		return new PageResult<>(toVOList(page.getRecords()), page.getTotal());
	}
	
	@Override
	public AlarmRecordVO getAlarmDetails(Long id) {
		return toVOList(List.of(getExisting(id))).get(0);
	}
	
	private void escalateToWorkOrder(AlarmRecord record, AlarmRule rule, BigDecimal metricValue) {
		try {
			Map<String, Object> facts = new HashMap<>();
			facts.put(rule.getMetric(), metricValue);
			
			TriggerWorkOrderRequest request = new TriggerWorkOrderRequest(
					bizTypeOf(rule.getSourceType()),
					record.getBizId(),
					record.getId(),
					record.getWarehouseId(),
					StrUtil.maxLength("[" + AlarmLevel.of(rule.getAlarmLevel()).getDesc() + "] " + rule.getRuleName(), 190),
					record.getAlarmContent(),
					facts);
			
			FeignResult<List<Long>> result = adminWorkOrderClient.triggerByRules(request);
			if (result != null && result.isSuccess() && result.data() != null && !result.data().isEmpty()) {
				record.setWorkOrderId(result.data().get(0));
				alarmRecordMapper.updateById(record);
			} else {
				log.warn("告警升级工单未命中建单规则：alarmId={}，admin响应={}", record.getId(), result);
			}
		} catch (Exception e) {
			log.warn("告警升级工单调用失败（admin服务不可用）：alarmId={}", record.getId(), e);
		}
	}
	
	/**
	 * 告警源到 admin 工单业务类型的映射
	 */
	private String bizTypeOf(Byte sourceType) {
		AlarmSourceType source = AlarmSourceType.of(sourceType);
		return switch (source) {
			case ENV, DEVICE_OFFLINE -> "DEVICE";
			case WEIGHT, SORT -> "PARCEL";
			case STOCK -> "INVENTORY";
			case PERFORMANCE -> null;
		};
	}
	
	private String buildContent(AlarmRule rule, BigDecimal metricValue) {
		String content = rule.getMetric() + "当前值 " + metricValue.toPlainString()
				+ "，命中规则[" + rule.getRuleName() + "]："
				+ rule.getMetric() + " " + rule.getCompareOp() + " " + rule.getThreshold().toPlainString();
		return StrUtil.maxLength(content, 490);
	}
	
	private AlarmRecord getExisting(Long id) {
		if (id == null) {
			throw new ServiceException("告警id不能为空");
		}
		AlarmRecord record = alarmRecordMapper.selectById(id);
		if (record == null) {
			throw new ServiceException("告警记录不存在");
		}
		return record;
	}
	
	private Long currentUserId() {
		try {
			return StpKit.SYS_USER.isLogin() ? StpKit.SYS_USER.getLoginIdAsLong() : null;
		} catch (Exception e) {
			return null;
		}
	}
	
	private List<AlarmRecordVO> toVOList(List<AlarmRecord> list) {
		if (list.isEmpty()) {
			return List.of();
		}
		
		//批量解析规则名与设备名，避免逐行查询
		Set<Long> ruleIds = list.stream().map(AlarmRecord::getRuleId).collect(Collectors.toSet());
		Set<Long> deviceIds = list.stream()
				.map(AlarmRecord::getDeviceId)
				.filter(java.util.Objects::nonNull)
				.collect(Collectors.toCollection(HashSet::new));
		
		Map<Long, String> ruleNames = alarmRuleMapper.selectByIds(ruleIds).stream()
				.collect(Collectors.toMap(AlarmRule::getId, AlarmRule::getRuleName));
		Map<Long, String> deviceNames = deviceIds.isEmpty() ? Map.of()
				: iotDeviceMapper.selectByIds(deviceIds).stream()
					.collect(Collectors.toMap(IotDevice::getId, IotDevice::getDeviceName));
		
		return list.stream().map(record -> {
			AlarmRecordVO vo = BeanUtil.copyProperties(record, AlarmRecordVO.class);
			vo.setRuleName(ruleNames.get(record.getRuleId()));
			vo.setDeviceName(record.getDeviceId() == null ? null : deviceNames.get(record.getDeviceId()));
			vo.setStatusDesc(AlarmStatus.of(record.getStatus()).getDesc());
			vo.setAlarmLevelDesc(AlarmLevel.of(record.getAlarmLevel()).getDesc());
			return vo;
		}).toList();
	}
}
