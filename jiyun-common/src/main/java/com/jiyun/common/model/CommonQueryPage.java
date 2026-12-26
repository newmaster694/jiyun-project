package com.jiyun.common.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 通用分页查询条件
 */
@Data
public class CommonQueryPage {
	@NotNull(message = "页码不能为空")
	@Min(value = 1, message = "页码最小为1")
	private final Integer number;
	
	@NotNull(message = "每页大小不能为空")
	@Min(value = 1, message = "每页大小最小为1")
	@Max(value = 100, message = "每页大小最大为100")
	private final Integer limit;
}
