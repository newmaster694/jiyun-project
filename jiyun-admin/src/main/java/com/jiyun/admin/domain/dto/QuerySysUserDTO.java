package com.jiyun.admin.domain.dto;

import com.jiyun.common.model.CommonQueryPage;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class QuerySysUserDTO extends CommonQueryPage {
	private String username;
	private Long roleId;
}
