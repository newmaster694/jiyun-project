package com.jiyun.common.annotation;

import java.lang.annotation.*;

/**
 * 标注在实体字段上，声明该字段在表中唯一
 */
@Documented
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Unique {
	String msg();
}
