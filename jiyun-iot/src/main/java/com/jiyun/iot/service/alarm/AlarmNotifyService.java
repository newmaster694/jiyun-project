package com.jiyun.iot.service.alarm;

import com.jiyun.common.model.PageResult;
import com.jiyun.iot.domain.entity.AlarmNotify;
import com.jiyun.iot.domain.entity.AlarmRecord;
import com.jiyun.iot.domain.entity.AlarmRule;

/**
 * 告警多渠道通知（任务书 2.6-(4)：站内信、邮件、短信、现场蜂鸣器）
 */
public interface AlarmNotifyService {
	
	/**
	 * 按规则配置的通知渠道分发告警通知并落库记录
	 */
	void dispatch(AlarmRecord record, AlarmRule rule);
	
	/**
	 * 我的站内信分页（含广播消息）
	 */
	PageResult<AlarmNotify> getMyNotifyPage(Integer number, Integer limit, Byte readFlag);
	
	/**
	 * 站内信标记已读
	 */
	void markRead(Long id);
	
	/**
	 * 我的站内信全部标记已读
	 */
	void markAllRead();
}
