package com.jiyun.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;

/**
 * 网关级统一异常处理：路由失败/服务不可用/超时等异常
 * 统一转换为与业务服务一致的 Result JSON 契约。
 * <p>
 * 业务异常仍由各服务内 jiyun-common 自动装配的 GlobalExceptionHandler 处理，
 * 网关只负责"请求没能到达服务"这一层的兜底。
 * <p>
 * Order(-2) 必须高于 Spring Boot 默认的 ErrorWebExceptionHandler(-1) 才能接管响应。
 */
@Slf4j
@Order(-2)
@RequiredArgsConstructor
@Component
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {
	
	private static final String FALLBACK_BODY = "{\"code\":5001,\"msg\":\"系统异常，请联系管理员\",\"data\":null}";
	
	private final ObjectMapper objectMapper;
	
	@Override
	public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
		ServerHttpResponse response = exchange.getResponse();
		if (response.isCommitted()) {
			return Mono.error(ex);
		}
		
		String msg = resolveMessage(ex);
		
		response.setStatusCode(HttpStatus.OK);
		response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
		
		byte[] body;
		try {
			body = objectMapper.writeValueAsBytes(Result.fail(msg));
		} catch (JsonProcessingException e) {
			body = FALLBACK_BODY.getBytes(StandardCharsets.UTF_8);
		}
		
		DataBuffer buffer = response.bufferFactory().wrap(body);
		return response.writeWith(Mono.just(buffer));
	}
	
	private String resolveMessage(Throwable ex) {
		if (ex instanceof NotFoundException) {
			//注册中心里没有可用实例
			return "服务暂不可用，请稍后重试";
		}
		if (ex instanceof TimeoutException || ex instanceof ConnectException) {
			return "后端服务响应超时，请稍后重试";
		}
		if (ex instanceof ResponseStatusException rse) {
			if (rse.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
				return "请求的资源不存在";
			}
			return "网关异常：" + rse.getStatusCode();
		}
		if (ex instanceof ServiceException) {
			return ex.getMessage();
		}
		
		log.error("网关异常", ex);
		return "系统异常，请联系管理员";
	}
}
