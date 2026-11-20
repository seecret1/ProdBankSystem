package com.github.seecret1.payment_service;

import com.github.seecret1.payment_service.client.CardSecurityClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.cloud.openfeign.EnableFeignClients;

@ComponentScan(basePackages = {
		"com.github.seecret1.payment_service",
		"com.github.seecret1.common",
		"com.github.seecret1.jwt_common.security",
})
@SpringBootApplication
@EnableConfigurationProperties
@EnableFeignClients(basePackageClasses = {
		CardSecurityClient.class
})
public class PaymentServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentServiceApplication.class, args);
	}

}
