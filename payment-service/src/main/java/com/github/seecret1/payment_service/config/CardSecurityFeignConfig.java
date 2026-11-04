package com.github.seecret1.payment_service.config;

import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(CardSecurityClientProperties.class)
public class CardSecurityFeignConfig {

    @Bean
    public RequestInterceptor cardSecurityInterceptor(CardSecurityClientProperties properties) {
        return template -> template.header(properties.getXInternalKey(), properties.getApiKey());
    }
}
