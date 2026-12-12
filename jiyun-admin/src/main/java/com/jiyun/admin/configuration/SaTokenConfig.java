package com.jiyun.admin.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.same.SaSameUtil;
import com.jiyun.common.security.StpKit;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 服务级鉴权已收缩为"内部接口守卫"：
 * 用户流量的统一鉴权由 jiyun-gateway 负责（白名单集中在网关），
 * 这里仅保护服务间接口——绕过网关直连本服务端口时，必须携带 Same-Token。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SaInterceptor(handle ->
						// 服务间内部接口：登录用户或 Same-Token 任一凭证即可
						// （/work/order/trigger 供 iot 告警升级工单，/work/order/internal/** 供 order 转发客诉工单）
						SaRouter.match("/work/order/trigger", "/work/order/internal/**")
								.free(r -> {
									if (!StpKit.SYS_USER.isLogin()) {
										SaSameUtil.checkCurrentRequestToken();
									}
								})))
				.addPathPatterns("/**");
	}
}
