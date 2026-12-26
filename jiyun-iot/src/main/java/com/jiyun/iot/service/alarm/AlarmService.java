package com.jiyun.iot.service.alarm;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.AlarmHandleDTO;
import com.jiyun.iot.domain.dto.QueryAlarmRecordDTO;
import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.entity.AlarmRule;
import com.jiyun.iot.domain.vo.AlarmRecordVO;

import java.math.BigDecimal;

/**
 * 告警中心（任务书 2.6-(3)(4)：告警产生、处理流转）
 */
public interface AlarmService {
	
	/**
	 * 产生一条告警：落库 + 环境联动 + 多渠道通知 + 紧急告警升级工单
	 *
	 * @return 新告警记录
	 */
	AlarmRecord raise(AlarmRule rule, BigDecimal metricValue, Long deviceId, Long warehouseId, Long bizId);
	
	/**
	 * 告警处理流转（处理中/已处理/已忽略），已处理的环境告警自动下发解除报警
	 */
	void handle(AlarmHandleDTO alarmHandleDTO);
	
	PageResult<AlarmRecordVO> getAlarmPage(Integer number, Integer limit, QueryAlarmRecordDTO condition);
	
	AlarmRecordVO getAlarmDetails(Long id);
}
