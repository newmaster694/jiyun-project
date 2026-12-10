package com.jiyun.iot.domain.vo;

import com.jiyun.iot.domain.entity.AlarmRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class AlarmRecordVO extends AlarmRecord {
	/**
	 * 命中规则名称
	 */
	private String ruleName;
	/**
	 * 相关设备名称
	 */
	private String deviceName;
	/**
	 * 状态中文描述
	 */
	private String statusDesc;
	/**
	 * 级别中文描述
	 */
	private String alarmLevelDesc;
}
