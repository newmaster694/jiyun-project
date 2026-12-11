package com.jiyun.common.config;

import cn.dev33.satoken.stp.StpInterface;
import com.jiyun.common.exception.GlobalExceptionHandler;
import com.jiyun.common.security.SessionStpInterface;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;

/**
 * Servlet Web 公共配置自动装配：全局异常处理器、会话式角色提供者。
 * 仅在 Servlet Web 应用且类路径存在 Sa-Token 时生效（网关等 WebFlux 应用不会装配）。
 * <p>
 * 注意：@SaCheckRole 一类的注解鉴权由 SaInterceptor 触发，各服务的 SaTokenConfig
 * 必须注册该拦截器，否则注解不会生效。
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = "cn.dev33.satoken.exception.NotLoginException")
public class JiyunWebAutoConfiguration {
	
	@Bean
	@ConditionalOnMissingBean(GlobalExceptionHandler.class)
	public GlobalExceptionHandler globalExceptionHandler() {
		return new GlobalExceptionHandler();
	}
	
	/**
	 * 未接入 jiyun-system 库的服务用会话快照提供角色，让 @SaCheckRole 跨服务可用。
	 * jiyun-admin 自己注册了查库版 StpInterface，会覆盖此默认实现。
	 */
	@Bean
	@ConditionalOnMissingBean(StpInterface.class)
	public StpInterface stpInterface() {
		return new SessionStpInterface();
	}
}
