package com.jiyun.admin.domain.vo;

import com.jiyun.admin.domain.enums.WorkOrderStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WorkOrderVO {
	private Long id;
	private String orderNo;
	private Byte woType;
	private String title;
	private Byte priority;
	private WorkOrderStatus status;
	private Long assigneeId;
	private String assigneeName;
	private String creatorName;
	private LocalDateTime assignedAt;
	private LocalDateTime deadline;
	private LocalDateTime finishedAt;
	private LocalDateTime createAt;

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
