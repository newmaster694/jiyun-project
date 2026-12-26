package com.jiyun.iot.service.alarm;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.dto.QueryAlarmRuleDTO;
import com.jiyun.iot.domain.entity.AlarmRule;

/**
 * 告警参数配置（任务书 2.6-(3)：阈值设置、增删改查、启停）
 */
public interface AlarmRuleService extends IService<AlarmRule> {
	
	PageResult<AlarmRule> getRulePage(Integer number, Integer limit, QueryAlarmRuleDTO condition);
	
	void changeEnabled(Long id, Boolean enabled);
}
