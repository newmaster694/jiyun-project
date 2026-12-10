package com.jiyun.admin.domain.vo;

import com.jiyun.admin.domain.entity.WorkOrderFlow;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
public class WorkOrderDetailsVO extends WorkOrderVO {
	private String content;
	private Long ruleId;
	private String ruleName;
	private Long alarmId;
	private String bizType;
	private Long bizId;
	private Long reviewerId;
	private LocalDateTime reviewTime;
	private String reviewRemark;
	private LocalDateTime updateAt;
	/**
	 * 工单流转轨迹
	 */
	private List<WorkOrderFlow> flows;
}
