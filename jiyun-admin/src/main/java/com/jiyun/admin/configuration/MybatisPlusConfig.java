package com.jiyun.admin.configuration;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.jiyun.admin.dao")
public class MybatisPlusConfig {
}
