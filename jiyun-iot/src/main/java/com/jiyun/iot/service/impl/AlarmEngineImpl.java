package com.jiyun.iot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jiyun.iot.dao.AlarmRecordMapper;
import com.jiyun.iot.dao.AlarmRuleMapper;
import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.domain.enums.AlarmSourceType;
import com.jiyun.iot.domain.enums.AlarmStatus;
import com.jiyun.iot.service.IAlarmEngine;
import com.jiyun.iot.service.IAlarmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class AlarmEngineImpl implements IAlarmEngine {
	
	private static final String PENDING_KEY_PREFIX = "jiyun:iot:alarm:pending:";
	
	private final AlarmRuleMapper alarmRuleMapper;
	private final AlarmRecordMapper alarmRecordMapper;
	private final IAlarmService alarmService;
	private final StringRedisTemplate stringRedisTemplate;
	
	@Override
	public List<AlarmRecord> evaluate(AlarmSourceType source, Map<String, BigDecimal> metrics,
	                                  Long deviceId, Long warehouseId, Long bizId) {
		if (metrics == null || metrics.isEmpty()) {
			return List.of();
		}
		
		LambdaQueryWrapper<AlarmRule> ruleWrapper = new LambdaQueryWrapper<>();
		ruleWrapper.eq(AlarmRule::getEnabled, true)
				.eq(AlarmRule::getSourceType, source.getCode())
				//规则限定设备时只对该设备生效，未限定则全部设备共用
				.and(w -> w.isNull(AlarmRule::getDeviceId).or().eq(deviceId != null, AlarmRule::getDeviceId, deviceId));
		List<AlarmRule> rules = alarmRuleMapper.selectList(ruleWrapper);
		
		List<AlarmRecord> raised = new ArrayList<>();
		for (AlarmRule rule : rules) {
			BigDecimal value = metrics.get(rule.getMetric());
			if (value == null) {
				continue;
			}
			
			if (!matches(value, rule)) {
				//指标回落，清除持续计时
				clearPending(rule, deviceId);
				continue;
			}
			
			if (!durationReached(rule, deviceId)) {
				continue;
			}
			
			if (hasUnhandledAlarm(rule, deviceId)) {
				continue;
			}
			
			raised.add(alarmService.raise(rule, value, deviceId, warehouseId, bizId));
			clearPending(rule, deviceId);
		}
		return raised;
	}
	
	/**
	 * 按规则比较符判断指标值是否超阈值
	 */
	private boolean matches(BigDecimal value, AlarmRule rule) {
		int cmp = value.compareTo(rule.getThreshold());
		return switch (rule.getCompareOp()) {
			case ">" -> cmp > 0;
			case ">=" -> cmp >= 0;
			case "<" -> cmp < 0;
			case "<=" -> cmp <= 0;
			case "=" -> cmp == 0;
			default -> {
				log.warn("告警规则[{}]的比较符非法：{}", rule.getRuleName(), rule.getCompareOp());
				yield false;
			}
		};
	}
	
	/**
	 * duration_sec 持续判定：首次超阈值时在 Redis 记时间戳，
	 * 持续超过 durationSec 秒返回 true；durationSec=0 立即触发
	 */
	private boolean durationReached(AlarmRule rule, Long deviceId) {
		int durationSec = rule.getDurationSec() == null ? 0 : rule.getDurationSec();
		if (durationSec <= 0) {
			return true;
		}
		
		String key = PENDING_KEY_PREFIX + rule.getId() + ":" + (deviceId == null ? 0 : deviceId);
		long now = Instant.now().getEpochSecond();
		
		String first = stringRedisTemplate.opsForValue().get(key);
		if (first == null) {
			stringRedisTemplate.opsForValue().set(key, String.valueOf(now), Duration.ofSeconds(durationSec + 300L));
			return false;
		}
		return now - Long.parseLong(first) >= durationSec;
	}
	
	private void clearPending(AlarmRule rule, Long deviceId) {
		String key = PENDING_KEY_PREFIX + rule.getId() + ":" + (deviceId == null ? 0 : deviceId);
		stringRedisTemplate.delete(key);
	}
	
	/**
	 * 冷却：同规则同设备已有未处理告警时不重复产生，防止5s周期上报刷爆告警表
	 */
	private boolean hasUnhandledAlarm(AlarmRule rule, Long deviceId) {
		LambdaQueryWrapper<AlarmRecord> queryWrapper = new LambdaQueryWrapper<>();
		queryWrapper.eq(AlarmRecord::getRuleId, rule.getId())
				.eq(AlarmRecord::getStatus, AlarmStatus.PENDING.getCode());
		if (deviceId != null) {
			queryWrapper.eq(AlarmRecord::getDeviceId, deviceId);
		} else {
			queryWrapper.isNull(AlarmRecord::getDeviceId);
		}
		return alarmRecordMapper.exists(queryWrapper);
	}
}
