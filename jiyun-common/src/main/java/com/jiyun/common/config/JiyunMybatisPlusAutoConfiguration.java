package com.jiyun.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.jiyun.common.datapermission.DataScopeRules;
import com.jiyun.common.datapermission.JiyunDataPermissionHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * MyBatis-Plus 公共配置自动装配：
 * 数据权限插件、分页插件、乐观锁插件、元数据填充，各服务无需重复定义。
 * 服务如有特殊需求，自行注册同类型 Bean 即可覆盖（ConditionalOnMissingBean）。
 */
@AutoConfiguration
@ConditionalOnClass(MybatisPlusInterceptor.class)
public class JiyunMybatisPlusAutoConfiguration {
	
	@Bean
	@ConditionalOnMissingBean(MybatisPlusInterceptor.class)
	public MybatisPlusInterceptor mybatisPlusInterceptor(ObjectProvider<DataScopeRules> dataScopeRules) {
		MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
		
		// DataScopeRules 由各服务的 DataScopeConfig 提供（一个服务一个 Bean）；
		// 用 ObjectProvider 而不是直接注入，是为了让没有数据权限的服务不必声明这个 Bean。
		// 数据权限必须排在分页之前：分页插件会先用原始 SQL 生成 count 语句，
		// 条件追加在它之后就会漏掉 count，导致总数能查到、列表却是空的。
		// 未注册任何隔离规则的服务不挂载此插件，避免无谓的 SQL 解析开销。
		DataScopeRules rules = dataScopeRules.getIfAvailable(DataScopeRules::empty);
		if (rules != null && !rules.isEmpty()) {
			interceptor.addInnerInterceptor(new DataPermissionInterceptor(new JiyunDataPermissionHandler(rules)));
		}
		
		interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
		interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
		return interceptor;
	}
	
	@Bean
	@ConditionalOnMissingBean(MetaObjectHandler.class)
	public MetaObjectHandler metaObjectHandler() {
		return new CommonMetaObjectHandler();
	}
}
