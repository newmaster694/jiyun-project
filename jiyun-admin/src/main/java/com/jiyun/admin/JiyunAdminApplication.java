package com.jiyun.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan(basePackages = "com.jiyun.admin.dao")
@SpringBootApplication
public class JiyunAdminApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(JiyunAdminApplication.class, args);
	}
}