package com.jiyun.common.validation;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.toolkit.SqlHelper;
import com.jiyun.common.annotation.CheckUnique;
import com.jiyun.common.annotation.Unique;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CheckUniqueValidator implements ConstraintValidator<CheckUnique, Object> {
	
	private record Rule(String property, String column, String message) {}
	
	private Class<Object> entityClass;
	private String idFieldName;
	private String keyColumn;
	private List<Rule> rules;
	
	/**
	 * Spring Boot 启动时对所有 @CheckUnique 执行一次
	 * @param anno annotation instance for a given constraint declaration
	 */
	@Override
	public void initialize(CheckUnique anno) {
		this.entityClass = (Class<Object>) anno.entity();
		
		//读取 entityClass 的 主键字段名（默认叫 id）
		this.idFieldName = anno.idField();
		
		//Mybatis-Plus 的 TableInfoHelper 类获取表信息（根据 entity 实体）
		TableInfo tableInfo = TableInfoHelper.getTableInfo(entityClass);
		if (tableInfo == null) {
			throw new IllegalStateException("未找到实体" + entityClass.getName() + "的 TableInfo，请确认它是 Mybatis-Plus 的映射实体");
		}
		
		//取主键列
		this.keyColumn = tableInfo.getKeyColumn();
		
		//构建 属性名->列名 映射表 （例：idCard -> id_card）
		Map<String, String> propColumn = tableInfo.getFieldList().stream()
				.collect(Collectors.toMap(TableFieldInfo::getProperty, TableFieldInfo::getColumn));
		
		List<Rule> list = new ArrayList<>();
		
		//遍历所有实体字段
		for (Field field : entityClass.getDeclaredFields()) {
			Unique unique = field.getAnnotation(Unique.class); //查找字段是否带 Unique 注解
			if (unique == null) {
				continue;
			}
			
			//判断属性是否可以映射到列
			String property = field.getName();
			String column = propColumn.get(property);
			if (column == null) {
				throw new IllegalArgumentException("实体" + entityClass.getSimpleName() + " 的属性 " + property + " 未映射到数据库列");
			}
			String message = unique.msg();
			
			list.add(new Rule(property, column, message)); //判断成功，可以加入列表
		}
		
		this.rules = list; //最后保存这个列表
	}
	
	@Override
	public boolean isValid(Object bean, ConstraintValidatorContext context) {
		if (bean == null) {
			return true;
		}
		
		//更新场景下的自身主键值：新增场景为 null
		Object idValue = readProperty(bean, idFieldName); //读取 Bean 的主键值
		
		boolean valid = true;
		context.disableDefaultConstraintViolation(); //关闭默认的违规消息
		
		//遍历 ruls 每条判重规则
		for (Rule rule : rules) {
			Object value = readProperty(bean, rule.property);//读取该字段值的 value
			if (value == null || (value instanceof CharSequence cs && StrUtil.isBlank(cs.toString()))) {
				continue;
			}
			
			//构造查询条件
			QueryWrapper<Object> queryWrapper = new QueryWrapper<>();
			queryWrapper.eq(rule.column, value);
			
			if (idValue != null && keyColumn != null) {//满足这个 if 则是更新场景，使用 ne 方法排除自身
				
				//假设要判重的字段是 username，那么这条分支的条件就是 where username=xxx and id <> 100（不等于100，即它自身）
				queryWrapper.ne(keyColumn, idValue);
			}
			
			//然后开始查库
			Boolean exists = SqlHelper.execute(entityClass, mapper -> mapper.exists(queryWrapper));
			if (Boolean.TRUE.equals(exists)) {
				valid = false;
				context.buildConstraintViolationWithTemplate(rule.message())
						.addPropertyNode(rule.property)
						.addConstraintViolation();
			}
		}
		
		return valid;
	}
	
	/**
	 * 读取属性值，属性不存在或不可读时返回 null
	 */
	private Object readProperty(Object bean, String name) {
		try {
			Field field = bean.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(bean);
		} catch (NoSuchFieldException | IllegalAccessException exception) {
			return null;
		}
	}
}
