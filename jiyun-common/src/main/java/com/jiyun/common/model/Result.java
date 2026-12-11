package com.jiyun.common.model;

public record Result<T>(Integer code, String msg, T data) {
	
	/**
	 * 凭证失效（未登录、会话缺权限快照）：前端应清 token 并跳登录页。
	 * 用专门的码而不是让前端去匹配中文提示文案，改文案就不会悄悄破坏登出逻辑。
	 */
	public static final int CODE_RELOGIN = 4011;
	
	/**
	 * 角色/权限不足：前端提示即可，不应踢出登录
	 */
	public static final int CODE_FORBIDDEN = 4031;
	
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
		return new Result<>(CODE_RELOGIN, msg, null);
	}
	
	public static Result<Void> forbidden(String msg) {
		return new Result<>(CODE_FORBIDDEN, msg, null);
	}
}
