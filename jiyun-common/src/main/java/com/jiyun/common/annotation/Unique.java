package com.jiyun.common.annotation;

import java.lang.annotation.*;

/**
 * 一条唯一性判重规则，只能作为 {@link CheckUnique#unique()} 的元素使用。
 * {@code @Target({})} 禁止把它直接标在字段上：规则集中在 @CheckUnique 里声明，
 * 避免出现「标了却没人读」的注解。
 */
@Documented
@Target({})
@Retention(RetentionPolicy.RUNTIME)
public @interface Unique {
	
	/** 需要判重的字段，写实体属性名（deviceCode）或数据库列名（device_code）都可以 */
	String column();
	
	/** 命中重复时的提示语 */
	String msg();
}
