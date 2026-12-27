package com.jiyun.admin.configuration;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaHttpMethod;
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
		registry.addInterceptor(new SaInterceptor(handle -> {
					//只允许服务间调用的内部接口：这里不查 isLogin，只查带没带 Same-Token（服务间调用凭证）
					SaRouter.match("/sys/user/internal/**") //（/sys/user/internal/unbind-warehouse 供 warehouse 删仓库时解除人员归属）
							.check(r -> SaSameUtil.checkCurrentRequestToken());
					
					//服务间内部接口：登录用户或 Same-Token 任一凭证即可
					SaRouter.match("/work/order/trigger", "/work/order/internal/**") //（/work/order/trigger 供 iot 告警升级工单，/work/order/internal/** 供 order 转发客诉工单）
							.free(r -> {
								if (!StpKit.SYS_USER.isLogin()) {//这里看是不是登录用户：是->直接放行，否则检查 Same-Token
									SaSameUtil.checkCurrentRequestToken();
								}
							});
					
					//接下来是登录用户检查（代替一下 @Sacheck 注解），第一个是操作日志模块
					SaRouter.match("/sys/operlog/**")
							.check(r -> {
								StpKit.SYS_USER.checkRole("admin");
							});
					
					//角色管理模块
					SaRouter.match("/sys/role/**")
							.check(r -> {
								StpKit.SYS_USER.checkRole("admin");
							});
					
					//用户管理模块
					SaRouter
							.match(SaHttpMethod.POST, SaHttpMethod.DELETE, SaHttpMethod.PUT).match("/sys/user")
							.match(SaHttpMethod.GET).match("/sys/user/page")
							.match(SaHttpMethod.GET).match("/sys/user/{id}")
							.match(SaHttpMethod.PUT).match("sys/user/warehouse-binding")
							.check(r -> {
								StpKit.SYS_USER.checkRole("admin");
							});
					
					SaRouter.match("/sys/user/options", "sys/user/brief")
							.check(r -> {
								StpKit.SYS_USER.checkRoleOr("admin", "warehourse_manager", "device_ops", "customer_service");
							});
					
					//工单管理模块
					SaRouter
							.match(SaHttpMethod.POST).match("/work/order")
							.check(r -> {
								StpKit.SYS_USER.checkRoleOr("admin", "customer_service", "warehourse_manager");
							});
					
					SaRouter
							.match(SaHttpMethod.PUT)
							.match("/work/order", "/work/order/review")
							.check(r -> {
								StpKit.SYS_USER.checkRoleOr("admin", "customer_service");
							});
					
					SaRouter
							.match(SaHttpMethod.PUT)
							.match("/work/order/process", "/work/order/submit", "/work/order/close")
							.check(r -> {
								StpKit.SYS_USER.checkRoleOr("admin", "customer_service", "warehourse_manager", "device_ops");
							});
					
					SaRouter.match("/work/order/my/**")
							.check(r -> {
								StpKit.SYS_USER.checkRoleOr("customer");
							});
					
					//工单规则管理模块
					SaRouter
							.match(SaHttpMethod.POST, SaHttpMethod.PUT, SaHttpMethod.DELETE)
							.match("/work/rule", "/work/rule/{id}/enable")
							.check(r -> {
								StpKit.SYS_USER.checkRole("admin");
							});
				}))
				.addPathPatterns("/**");
	}
}
