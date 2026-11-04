package com.github.seecret1.payment_service.config;

import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(CardServiceClientProperties.class)
public class CardServiceFeignConfig {

    @Bean
    public RequestInterceptor cardServiceRequestInterceptor(CardServiceClientProperties properties) {
        return template -> template.header(properties.headerName(), properties.apiKey());
    }
}
