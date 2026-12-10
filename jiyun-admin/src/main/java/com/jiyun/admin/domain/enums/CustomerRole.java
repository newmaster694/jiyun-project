package com.jiyun.admin.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * 客户角色（customer.role 的合法取值）
 */
@Getter
@RequiredArgsConstructor
public enum CustomerRole {
	
	PERSONAL("个人"),
	STUDENT("学生"),
	MERCHANT("商家");
	
	private final String value;
	
	public static boolean isValid(String value) {
		return Arrays.stream(values()).anyMatch(item -> item.value.equals(value));
	}
}
