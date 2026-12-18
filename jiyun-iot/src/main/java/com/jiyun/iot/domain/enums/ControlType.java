package com.jiyun.iot.domain.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 环境联动控制类型（iot_env_control_log.control_type）
 */
@Getter
@RequiredArgsConstructor
public enum ControlType {
	
	FAN_ON((byte) 1, "开排风扇"),
	FAN_OFF((byte) 2, "关排风扇"),
	ALARM_ON((byte) 3, "声光报警"),
	ALARM_OFF((byte) 4, "解除报警");
	
	@EnumValue
	@JsonValue
	private final byte code;
	private final String desc;
}
