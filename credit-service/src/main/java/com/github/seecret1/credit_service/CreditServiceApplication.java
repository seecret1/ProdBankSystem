package com.github.seecret1.credit_service;

import com.github.seecret1.credit_service.client.UserServiceClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = {
		"com.github.seecret1.credit_service",
		"com.github.seecret1.common",
		"com.github.seecret1.jwt_common.security",
})
@EnableFeignClients(basePackageClasses = UserServiceClient.class)
public class CreditServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(CreditServiceApplication.class, args);
	}

}
