package com.jiyun.admin.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkOrderVO {
	private Long id;
	private String orderNo;
	private Byte woType;
	private String title;
	private Byte priority;
	private Byte status;
	/**
	 * 状态中文描述
	 */
	private String statusDesc;
	private Long assigneeId;
	private String assigneeName;
	private String creatorName;
	private LocalDateTime assignedAt;
	private LocalDateTime deadline;
	private LocalDateTime finishedAt;
	private LocalDateTime createAt;
}
