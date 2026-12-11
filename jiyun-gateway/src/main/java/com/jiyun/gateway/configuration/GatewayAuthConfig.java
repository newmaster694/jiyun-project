package com.jiyun.gateway.configuration;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import com.jiyun.common.model.Result;
import com.jiyun.gateway.common.StpCustomerUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * 网关统一鉴权（全站唯一鉴权入口，白名单集中维护）：
 * <ul>
 *   <li>登录/注册/设备回调/公开防伪验证 → 放行</li>
 *   <li>/customer/**、/order/customer/** → 客户会话校验</li>
 *   <li>其余全部 → 员工会话校验</li>
 * </ul>
 * 服务间接口（internal/Same-Token）走注册中心直连，不经过网关。
 */
@Configuration
public class GatewayAuthConfig {
	
	/**
	 * 免鉴权白名单
	 */
	private static final String[] WHITE_LIST = {
			// 员工登录
			"/sys/user/login/**",
			// 客户登录/注册
			"/customer/login", "/customer/register",
			// 设备回调（warehouse 入库质检/分拣回报）
			"/wms/inbound/report", "/wms/sort/task/start", "/wms/sort/task/finish", "/wms/sort/task/jam",
			// 设备回调（iot 环境上报/心跳/OTA回报）
			"/iot/env/report", "/iot/device/heartbeat", "/iot/ota/report",
			// 公开接口（面单扫码防伪验证）
			"/logistics/waybill/verify",
			// 错误转发与监控端点
			"/error", "/actuator/**"
	};
	
	@Bean
	public SaReactorFilter saReactorFilter() {
		return new SaReactorFilter()
				.addInclude("/**")
				.addExclude("/favicon.ico")
				.setAuth(obj -> {
					//白名单直接放行
					SaRouter.match(WHITE_LIST).stop();
					
					//客户路由：必须持有客户 token
					//（/work/order/customer/** 是客户查看自己客诉工单的只读接口，落在 admin 服务）
					SaRouter.match("/customer/**", "/order/customer/**", "/work/order/customer/**")
							.check(r -> StpCustomerUtil.checkLogin())
							.stop();
					
					//其余路由：必须持有员工 token
					SaRouter.match("/**").check(r -> StpUtil.checkLogin());
				})
				.setError(e -> {
					// 错误码与 jiyun-common 的 GlobalExceptionHandler 保持一致：
					// 4011 前端清 token 跳登录，4031 只提示不踢出
					if (e instanceof NotLoginException) {
						return Result.reLogin("未登录或登录已过期，请重新登录");
					}
					if (e instanceof NotRoleException nre) {
						return Result.forbidden("无权限：需要角色 " + nre.getRole());
					}
					if (e instanceof NotPermissionException npe) {
						return Result.forbidden("无权限：需要权限 " + npe.getPermission());
					}
					return Result.fail("鉴权失败：" + e.getMessage());
				});
	}
	
	/**
	 * 网关全局跨域配置（前端 Vue 开发调试）
	 */
	@Bean
	public CorsWebFilter corsWebFilter() {
		CorsConfiguration config = new CorsConfiguration();
		config.addAllowedOriginPattern("*");
		config.addAllowedHeader("*");
		config.addAllowedMethod("*");
		config.setAllowCredentials(true);
		config.setMaxAge(3600L);
		
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return new CorsWebFilter(source);
	}
}
