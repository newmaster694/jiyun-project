package com.jiyun.warehouse.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 本服务没有服务间内部接口，所以不做 Same-Token 守卫；
 * 注册 SaInterceptor 的唯一目的是让 @SaCheckRole 注解生效
 * （Sa-Token 的注解鉴权由这个拦截器触发，不注册注解就是死代码）。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SaInterceptor()).addPathPatterns("/**");
	}
}
