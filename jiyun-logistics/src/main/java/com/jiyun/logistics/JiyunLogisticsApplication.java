package com.jiyun.logistics;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class JiyunLogisticsApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(JiyunLogisticsApplication.class, args);
	}
}
