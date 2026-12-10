package com.jiyun.admin.service;

import com.jiyun.admin.domain.dto.TriggerWorkOrderDTO;

import java.util.List;

/**
 * 规则引擎自动建单服务：接收业务模块上报的异常事实数据，
 * 匹配启用的工单规则后自动创建工单（任务书 2.8-(1) 异常识别）
 */
public interface IWorkOrderTriggerService {
	
	/**
	 * @return 命中规则后创建的工单id列表，未命中任何规则时为空列表
	 */
	List<Long> triggerByRules(TriggerWorkOrderDTO triggerWorkOrderDTO);
}
