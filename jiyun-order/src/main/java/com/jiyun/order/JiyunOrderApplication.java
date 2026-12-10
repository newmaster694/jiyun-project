package com.jiyun.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class JiyunOrderApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(JiyunOrderApplication.class, args);
	}
}
