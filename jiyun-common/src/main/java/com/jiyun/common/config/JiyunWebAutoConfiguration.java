package com.jiyun.common.config;

import cn.dev33.satoken.stp.StpInterface;
import com.jiyun.common.exception.GlobalExceptionHandler;
import com.jiyun.common.security.SessionStpInterface;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.utils.RedisIDWorker;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Servlet Web 公共配置自动装配：sys_user 会话体系注册、全局异常处理器、会话式角色提供者。
 * 仅在 Servlet Web 应用且类路径存在 Sa-Token 时生效（网关等 WebFlux 应用不会装配）。
 * <p>
 * 注意：@SaCheckRole 一类的注解鉴权由 SaInterceptor 触发，各服务的 SaTokenConfig
 * 必须注册该拦截器，否则注解不会生效。
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET) //这个配置类只会在 Servlet 应用里面生效（Gateway-Service 是响应式框架，不会生效这个Bean）
@ConditionalOnClass(name = "cn.dev33.satoken.exception.NotLoginException")
public class JiyunWebAutoConfiguration {
	
	/**
	 * 容器启动阶段就把 sys_user 会话体系注册进 SaManager。
	 * <p>
	 * 各服务代码里 {@code StpKit.SYS_USER} 的引用都藏在方法体或 lambda 里，注解鉴权又早于它们执行，
	 * 于是「这个接口能不能过」取决于本次进程此前有没有人恰好碰过 StpKit——必须在这里固定下来。
	 * 注册语义见 {@link StpKit#register()}。
	 */
	@PostConstruct
	public void registerStpLogic() {
		StpKit.register();
	}
	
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
	
	@Bean
	@ConditionalOnClass(StringRedisTemplate.class)
	public RedisIDWorker redisIDWorker(StringRedisTemplate stringRedisTemplate) {
		return new RedisIDWorker(stringRedisTemplate);
	}
}
