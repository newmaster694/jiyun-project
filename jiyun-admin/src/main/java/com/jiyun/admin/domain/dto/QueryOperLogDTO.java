package com.jiyun.admin.domain.dto;

import com.jiyun.common.model.CommonQueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
public class QueryOperLogDTO extends CommonQueryPage {
	private Long userId;
	private String username;
	private String module;
	private String operType;
	private Boolean status;
	private LocalDateTime beginTime;
	private LocalDateTime endTime;
}
