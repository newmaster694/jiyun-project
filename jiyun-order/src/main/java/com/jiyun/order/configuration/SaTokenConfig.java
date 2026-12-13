package com.jiyun.order.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.same.SaSameUtil;
import com.jiyun.common.security.StpKit;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 服务级鉴权已收缩为"内部接口守卫"：
 * 登录态校验由 jiyun-gateway 统一负责（/order/customer/** 只保证已登录，客户角色准入在接口上标 @SaCheckRole），
 * 这里仅保护服务间接口——绕过网关直连本服务端口时，必须携带 Same-Token。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SaInterceptor(handle ->
						// 服务间内部接口（warehouse RFID匹配/称重回写、logistics 状态推进、admin 订单归属校验）：登录用户或 Same-Token
						SaRouter.match("/order/parcel/internal/**", "/order/internal/**")
								.free(r -> {
									if (!StpKit.SYS_USER.isLogin()) {
										SaSameUtil.checkCurrentRequestToken();
									}
								})))
				.addPathPatterns("/**");
	}
}
