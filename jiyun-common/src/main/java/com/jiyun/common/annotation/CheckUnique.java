package com.jiyun.common.annotation;

import com.jiyun.common.validation.CheckUniqueValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CheckUniqueValidator.class)
public @interface CheckUnique {
	
	/** 对应的实体类，决定查哪张表 */
	Class<?> entity();
	
	/** 被校验对象的主键属性名，更新时用于排除自身；新增时该值为 null 则不排除 */
	String idField() default "id";
	
	String message() default "";
	
	Class<?>[] groups() default {};
	
	Class<? extends Payload>[] payload() default {};
}
