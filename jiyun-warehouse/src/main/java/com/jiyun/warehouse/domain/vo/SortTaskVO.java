package com.jiyun.warehouse.domain.vo;

import com.jiyun.warehouse.domain.enums.SortTaskStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SortTaskVO {
	private Long id;
	private String taskNo;
	private Long parcelId;
	private Long deviceId;
	private Byte channelNo;
	private String channelName;
	private String cmdTopic;
	private String cmdPayload;
	private SortTaskStatus status;
	private LocalDateTime issuedAt;
	private LocalDateTime finishedAt;
	private String resultTopic;
	private String failReason;
	private Long interveneUserId;
	private LocalDateTime createTime;

	/**
	 * 状态中文描述
	 */
	public String getStatusDesc() {
		return status == null ? null : status.getDesc();
	}
}
