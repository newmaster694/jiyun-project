package com.jiyun.admin.anno;

import com.jiyun.admin.aop.OperLogAspect;
import com.jiyun.admin.domain.enums.OperationType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标注在 Controller 方法上，由 {@link OperLogAspect} 切面记录操作日志
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperLog {
	
	/**
	 * 业务模块，如 "系统用户"
	 */
	String module();
	
	/**
	 * 操作类型
	 */
	OperationType type();
	
	/**
	 * 操作描述
	 */
	String content() default "";
}
