package com.jiyun.gateway.configuration;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import com.jiyun.common.model.Result;
import com.jiyun.common.security.JiyunSessions;
import com.jiyun.common.security.RoleCodes;
import com.jiyun.common.security.StpKit;
import com.jiyun.common.security.UserScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

/**
 * 网关统一鉴权（全站唯一鉴权入口，白名单集中维护）：
 * <ul>
 *   <li>登录/设备回调/公开防伪验证 → 放行</li>
 *   <li>自助路由（当前用户信息、登出）→ 只校验登录</li>
 *   <li>客户端路由 → 要求持有 customer 角色</li>
 *   <li>其余全部 → 要求 sys_user 登录，且不能是纯客户账号</li>
 * </ul>
 * 员工和客户都是 sys_user 的账号、共用同一套会话，所以「客户只能访问自己那几个接口」
 * 这条边界不能再靠 token 类型区分，只能按会话快照里的角色裁：
 * 纯客户账号在这里被挡在管理端路由之外，各服务里的 {@code @SaCheckRole} 负责更细的岗位判定。
 * 服务间接口（internal/Same-Token）走注册中心直连，不经过网关。
 */
@Configuration
public class GatewayAuthConfig {
	
	/**
	 * 免鉴权白名单
	 */
	private static final String[] WHITE_LIST = {
			// 登录（员工与客户同一入口）
			"/sys/user/login/**",
			// 设备回调（warehouse 入库质检/分拣回报）
			"/wms/inbound/report", "/wms/sort/task/start", "/wms/sort/task/finish", "/wms/sort/task/jam",
			// 设备回调（iot 环境上报/心跳/OTA回报）
			"/iot/env/report", "/iot/device/heartbeat", "/iot/ota/report",
			// 公开接口（面单扫码防伪验证）
			"/logistics/waybill/verify",
			// 错误转发与监控端点
			"/error", "/actuator/**"
	};
	
	/**
	 * 客户端路由：下单、查自己的订单、查自己的客诉工单
	 */
	private static final String[] CUSTOMER_ROUTES = {
			"/order/customer/**", "/work/order/my", "/work/order/my/**"
	};
	
	/**
	 * 两端共用的自助路由：只校验登录，不按角色裁。
	 * 客户也要拿当前用户信息和登出，放进 CUSTOMER_ROUTES 反而会把员工挡在外面。
	 */
	private static final String[] COMMON_ROUTES = {
			"/sys/user/me", "/sys/user/logout"
	};
	
	/**
	 * 纯客户账号命中管理端路由时，403 提示里代替角色名，让前端能看懂是被「客户身份」挡住的
	 */
	private static final String STAFF_ONLY_HINT = "任一员工角色";
	
	@Bean
	public SaReactorFilter saReactorFilter() {
		return new SaReactorFilter()
				.addInclude("/**")
				.addExclude("/favicon.ico")
				.setAuth(obj -> {
					//白名单直接放行
					SaRouter.match(WHITE_LIST).stop();
					
					//自助路由：只要登录了就能访问（客户端和管理端共用）
					SaRouter.match(COMMON_ROUTES).check(r -> StpKit.SYS_USER.checkLogin()).stop();
					
					//客户端路由：必须是挂了 customer 角色的账号
					SaRouter.match(CUSTOMER_ROUTES).check(r -> {
						if (!requireScope().hasRole(RoleCodes.CUSTOMER)) {
							throw new NotRoleException(RoleCodes.CUSTOMER);
						}
					}).stop();
					
					//其余路由：必须持有 sys_user token，且不能是纯客户账号
					SaRouter.match("/**").check(r -> {
						StpKit.SYS_USER.checkLogin();
						if (requireScope().isCustomerOnly()) {
							throw new NotRoleException(STAFF_ONLY_HINT);
						}
					});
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
	 * 取当前会话的权限快照；升级前签发的 token 没有快照，按「需要重新登录」处理，
	 * 不能当成「没有任何角色」静默放行或静默拒绝。
	 */
	private UserScope requireScope() {
		UserScope scope = JiyunSessions.currentUserScope();
		if (scope == null) {
			throw new NotLoginException("", NotLoginException.INVALID_TOKEN, "登录凭证缺少角色信息，请重新登录");
		}
		return scope;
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
