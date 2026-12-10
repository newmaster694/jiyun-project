package com.jiyun.admin.aop;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.servlet.JakartaServletUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiyun.admin.anno.OperLog;
import com.jiyun.admin.utils.StpCustomerUtil;
import com.jiyun.admin.dao.CustomerMapper;
import com.jiyun.admin.dao.SysUserMapper;
import com.jiyun.admin.domain.dto.AuthDTO;
import com.jiyun.admin.domain.entity.Customer;
import com.jiyun.admin.domain.entity.SysOperLog;
import com.jiyun.admin.domain.entity.SysUser;
import com.jiyun.admin.service.ISysOperLogService;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 操作日志切面：拦截 {@link OperLog} 注解的方法，记录操作审计信息
 */
@Slf4j
@Aspect
@RequiredArgsConstructor
@Component
public class OperLogAspect {
	
	private final ISysOperLogService sysOperLogService;
	private final SysUserMapper sysUserMapper;
	private final CustomerMapper customerMapper;
	private final ObjectMapper objectMapper;
	
	@Around("@annotation(operLog)")
	public Object around(ProceedingJoinPoint joinPoint, OperLog operLog) throws Throwable {
		SysOperLog entity = new SysOperLog();
		
		entity.setModule(operLog.module());
		entity.setOperType(operLog.type().name());
		entity.setOperContent(StrUtil.blankToDefault(operLog.content(), operLog.type().name()));
		entity.setMethod(joinPoint.getSignature().getDeclaringTypeName() + "." + joinPoint.getSignature().getName());
		
		fillRequestInfo(entity, joinPoint.getArgs());
		
		try {
			Object result = joinPoint.proceed();
			entity.setStatus(true);
			return result;
		} catch (Throwable e) {
			entity.setStatus(false);
			entity.setErrorMsg(StrUtil.maxLength(e.getMessage(), 490));
			throw e;
		} finally {
			//放在 finally 里：登录接口执行成功后才有会话，此时才能取到操作人
			fillOperator(entity);
			sysOperLogService.saveLog(entity);
		}
	}
	
	private void fillRequestInfo(SysOperLog entity, Object[] args) {
		ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
		if (attributes == null) {
			return;
		}
		
		HttpServletRequest request = attributes.getRequest();
		entity.setRequestUrl(StrUtil.maxLength(request.getRequestURI(), 250));
		entity.setIp(JakartaServletUtil.getClientIP(request));
		entity.setRequestParam(buildParamJson(args));
	}
	
	/**
	 * 序列化请求参数，过滤无法序列化的对象，并对登录凭据脱敏
	 */
	private String buildParamJson(Object[] args) {
		if (args == null || args.length == 0) {
			return null;
		}
		
		List<Object> params = new ArrayList<>();
		for (Object arg : args) {
			if (arg instanceof ServletRequest || arg instanceof ServletResponse || arg instanceof MultipartFile) {
				continue;
			}
			//AuthDTO 的 certificate 是密码等敏感凭据，只记录 principal
			if (arg instanceof AuthDTO authDTO) {
				params.add(Collections.singletonMap("principal", authDTO.principal()));
				continue;
			}
			if (arg != null) {
				params.add(arg);
			}
		}
		
		try {
			return StrUtil.maxLength(objectMapper.writeValueAsString(params), 2000);
		} catch (Exception e) {
			log.warn("操作日志参数序列化失败", e);
			return null;
		}
	}
	
	/**
	 * 填充操作人信息，未登录（如登录失败）时留空
	 */
	private void fillOperator(SysOperLog entity) {
		try {
			if (StpUtil.isLogin()) {
				long userId = StpUtil.getLoginIdAsLong();
				entity.setUserId(userId);
				SysUser user = sysUserMapper.selectById(userId);
				if (user != null) {
					entity.setUsername(user.getUsername());
				}
			} else if (StpCustomerUtil.isLogin()) {
				long customerId = StpCustomerUtil.getLoginIdAsLong();
				entity.setUserId(customerId);
				Customer customer = customerMapper.selectById(customerId);
				if (customer != null) {
					entity.setUsername(customer.getUsername());
				}
			}
		} catch (Exception e) {
			log.warn("操作日志填充操作人失败", e);
		}
	}
}
