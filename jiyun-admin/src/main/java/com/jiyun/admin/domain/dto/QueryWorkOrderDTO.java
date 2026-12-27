package com.jiyun.admin.domain.dto;

import com.jiyun.common.model.CommonQueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryWorkOrderDTO extends CommonQueryPage {
	private String orderNo;
	private Byte woType;
	private Byte status;
	private Byte priority;
	private Long assigneeId;
	private String bizType;
	private Long bizId;
	
	private LocalDateTime beginTime;
	private LocalDateTime endTime;
}
