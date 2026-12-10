package com.jiyun.warehouse.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * Excel 导入结果反馈：成功/失败行数 + 每行失败原因
 */
@Data
@AllArgsConstructor
public class ImportResultVO {
	private Integer total;
	private Integer successCount;
	private Integer failCount;
	private List<String> errors;
}
