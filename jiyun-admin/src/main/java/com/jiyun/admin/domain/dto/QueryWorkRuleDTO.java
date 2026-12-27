package com.jiyun.admin.domain.dto;

import com.jiyun.common.model.CommonQueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryWorkRuleDTO extends CommonQueryPage {
	private String ruleName;
	private Byte woType;
	private Boolean enabled;
}
