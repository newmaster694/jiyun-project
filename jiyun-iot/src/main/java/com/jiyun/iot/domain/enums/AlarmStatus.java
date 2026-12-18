package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.jiyun.common.exception.ServiceException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;

/**
 * 告警处理状态（alarm_record.status），集中定义合法流转：
 * <pre>
 * 未处理 → 处理中 / 已处理 / 已忽略
 * 处理中 → 已处理 / 已忽略
 * 已处理、已忽略为终态
 * </pre>
 */
@Getter
@RequiredArgsConstructor
public enum AlarmStatus {
	
	PENDING((byte) 0, "未处理"),
	HANDLING((byte) 1, "处理中"),
	HANDLED((byte) 2, "已处理"),
	IGNORED((byte) 3, "已忽略");
	
	private static final Map<AlarmStatus, Set<AlarmStatus>> TRANSITIONS = Map.of(
			PENDING, Set.of(HANDLING, HANDLED, IGNORED),
			HANDLING, Set.of(HANDLED, IGNORED),
			HANDLED, Set.of(),
			IGNORED, Set.of());
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
	
	public static AlarmStatus of(Byte code) {
		return Arrays.stream(values())
				.filter(item -> item.code == code)
				.findFirst()
				.orElseThrow(() -> new ServiceException("未知的告警状态：" + code));
	}
	
	/**
	 * 校验能否流转到目标状态
	 */
	public void checkTransition(AlarmStatus target) {
		if (!TRANSITIONS.get(this).contains(target)) {
			throw new ServiceException("告警当前状态[" + desc + "]不允许流转为[" + target.getDesc() + "]");
		}
	}
}
