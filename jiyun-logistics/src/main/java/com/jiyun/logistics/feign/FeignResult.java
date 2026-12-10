package com.jiyun.logistics.feign;

/**
 * 被调服务统一响应结构（与 jiyun-common 的 Result 对齐，仅用于反序列化）
 */
public record FeignResult<T>(Integer code, String msg, T data) {
	
	public boolean isSuccess() {
		return code != null && (code == 2001 || code == 2002);
	}
}
