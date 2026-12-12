package com.jiyun.iot.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.same.SaSameUtil;
import com.jiyun.common.security.StpKit;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 服务级鉴权已收缩为"内部接口守卫"：
 * 用户流量与设备回调的鉴权/放行由 jiyun-gateway 统一负责，
 * 这里仅保护服务间接口——绕过网关直连本服务端口时，必须携带 Same-Token。
 */
@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
	
	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		registry.addInterceptor(new SaInterceptor(handle ->
						// 服务间内部接口（warehouse 分拣指令下发、仓库归属回填）：登录用户或 Same-Token
						SaRouter.match("/iot/command/**", "/iot/device/internal/**")
								.free(r -> {
									if (!StpKit.SYS_USER.isLogin()) {
										SaSameUtil.checkCurrentRequestToken();
									}
								})))
				.addPathPatterns("/**");
	}
}
