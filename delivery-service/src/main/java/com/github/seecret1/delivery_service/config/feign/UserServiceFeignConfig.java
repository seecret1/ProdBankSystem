package com.github.seecret1.delivery_service.config.feign;

import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(UserServiceClientProperties.class)
public class UserServiceFeignConfig {

    @Bean
    public RequestInterceptor userServiceRequestInterceptor(UserServiceClientProperties properties) {
        return template -> template.header(properties.headerName(), properties.apiKey());
    }
}
