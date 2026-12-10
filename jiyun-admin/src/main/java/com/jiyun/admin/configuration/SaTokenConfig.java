package com.jiyun.admin.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.jiyun.admin.utils.StpCustomerUtil;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 拦截器配置：员工端与客户端分别校验各自的会话
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SaInterceptor(handle -> {
					// 客户端路由：除登录、注册接口外必须持有客户 token
					SaRouter.match("/customer/**")
							.notMatch("/customer/login", "/customer/register")
							.check(r -> StpCustomerUtil.checkLogin());
					
					// 其余路由：除员工登录接口、错误转发和监控端点外必须持有员工 token
					SaRouter.notMatch("/customer/**")
							.notMatch("/sys/user/login/**")
							.notMatch("/error", "/actuator/**")
							.check(r -> StpUtil.checkLogin());
				}))
				.addPathPatterns("/**");
	}
}
