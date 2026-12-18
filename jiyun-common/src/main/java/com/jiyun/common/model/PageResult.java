package com.jiyun.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * NON_NULL 覆盖 Nacos 共享配置的 non_empty：0 行时 records 也要输出为 []，
 * 不能因为空列表被省略而让前端拿到 undefined。
 */
@Data
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PageResult <T>{
	private List<T> records;
	private Long total;
}
