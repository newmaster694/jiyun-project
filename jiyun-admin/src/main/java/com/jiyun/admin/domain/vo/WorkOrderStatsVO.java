package com.jiyun.admin.domain.vo;

import lombok.Data;

import java.util.Map;

/**
 * 工单统计（任务书 2.8-(3)：工单总量、异常原因分布、处理时效）
 */
@Data
public class WorkOrderStatsVO {
	/**
	 * 工单总量
	 */
	private Long total;
	
	/**
	 * 各状态工单数量（key 为状态中文描述）
	 */
	private Map<String, Long> statusCount;
	
	/**
	 * 各类型工单数量（key 为类型：1质检 2设备维修 3库存盘点 4客诉）
	 */
	private Map<Byte, Long> typeCount;
	
	/**
	 * 平均处理时长（小时，分配到完成）
	 */
	private Double avgHandleHours;
}
