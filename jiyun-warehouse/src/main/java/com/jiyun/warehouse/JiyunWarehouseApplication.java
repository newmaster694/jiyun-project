package com.jiyun.warehouse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class JiyunWarehouseApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(JiyunWarehouseApplication.class, args);
	}
}
