package com.jiyun.common.exception;

/**
 * 凭证已失效、必须重新登录。
 * <p>
 * 与 {@link ServiceException} 区分开，是为了让前端拿到 4011 这个稳定信号去清 token 跳登录页。
 * 如果只抛 ServiceException，前端只能靠匹配中文提示文案来判断，文案一改登出逻辑就悄悄失效。
 */
public class ReLoginException extends RuntimeException {
	
	public ReLoginException(String message) {
		super(message);
	}
}
