package com.jiyun.logistics.configuration;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * 分页/乐观锁插件与元数据填充已由 jiyun-common 自动装配提供，
 * 这里只保留本服务的 Mapper 扫描路径
 */
@Configuration
@MapperScan("com.jiyun.logistics.dao")
public class MybatisPlusConfig {
}
