package com.jiyun.common.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PageResult <T>{
	private List<T> records;
	private Long total;
}
