package com.github.seecret1.delivery_service;

import com.github.seecret1.delivery_service.client.UserServiceClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = {
		"com.github.seecret1.delivery_service",
		"com.github.seecret1.common",
		"com.github.seecret1.jwt_common.security"
})
@EnableConfigurationProperties
@EnableFeignClients(basePackageClasses = UserServiceClient.class)
public class DeliveryServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(DeliveryServiceApplication.class, args);
	}

}
