package com.jiyun.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * NON_NULL 覆盖 Nacos 共享配置的 non_empty：否则空集合会被整个省略，
 * 前端拿到的 data 是 undefined 而不是 []。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Result<T>(Integer code, String msg, T data) {
	
	public static <T> Result<T> success(String msg, T data) {
		return new Result<>(2001, msg, data);
	}
	
	public static Result<Void> success(String msg) {
		return new Result<>(2002, msg, null);
	}
	
	public static Result<Void> fail(String msg) {
		return new Result<>(5001, msg, null);
	}
	
	public static Result<Void> reLogin(String msg) {
		return new Result<>(4011, msg, null);
	}
	
	public static Result<Void> forbidden(String msg) {
		return new Result<>(4031, msg, null);
	}
}
