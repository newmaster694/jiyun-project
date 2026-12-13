package com.jiyun.common.model;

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
