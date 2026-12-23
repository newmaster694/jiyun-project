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
		
		//构建 属性名->列名（例：idCard -> id_card）和 列名->属性名 两张映射表
		Map<String, String> columnOfProperty = tableInfo.getFieldList().stream()
				.collect(Collectors.toMap(TableFieldInfo::getProperty, TableFieldInfo::getColumn));
		
		Map<String, String> propertyOfColumn = tableInfo.getFieldList().stream()
				.collect(Collectors.toMap(TableFieldInfo::getColumn, TableFieldInfo::getProperty));
		
		List<Rule> list = new ArrayList<>();
		
		//逐条翻译 @CheckUnique#unique() 里声明的判重规则
		for (Unique unique : anno.unique()) {
			String declared = unique.column();
			
			//规则里写属性名或列名都认：查值要用属性名（反射读 DTO），拼 SQL 要用列名
			String property = columnOfProperty.containsKey(declared) ? declared : propertyOfColumn.get(declared);
			if (property == null) {
				throw new IllegalArgumentException("实体" + entityClass.getSimpleName() + " 没有 " + declared + " 这个属性或列");
			}
			
			list.add(new Rule(property, columnOfProperty.get(property), unique.msg()));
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
