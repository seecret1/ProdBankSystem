package com.github.seecret1.cardservice.config.feign;

import com.github.seecret1.cardservice.config.feign.rest.UserServiceClientProperties;
import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(UserServiceClientProperties.class)
public class UserServiceFeignConfig {

    @Bean
    public RequestInterceptor userServiceRequestInterceptor(UserServiceClientProperties properties) {
        return template -> template.header(properties.getHeaderName(), properties.getApiKey());
    }
}
