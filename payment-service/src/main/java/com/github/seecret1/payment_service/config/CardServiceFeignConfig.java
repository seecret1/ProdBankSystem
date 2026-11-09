package com.github.seecret1.payment_service.config;

import com.github.seecret1.common.config.feign.FeignClientLoggerInterceptor;
import feign.Logger;
import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(CardServiceClientProperties.class)
public class CardServiceFeignConfig {

    @Bean
    public Logger feignLogger() {
        return new FeignClientLoggerInterceptor();
    }

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    @Bean
    public Retryer retryer() {
        return Retryer.NEVER_RETRY;
    } //TODO: продумать стратегию

    @Bean
    public RequestInterceptor cardServiceRequestInterceptor(CardServiceClientProperties properties) {
        return template -> template.header(properties.headerName(), properties.apiKey());
    }
}
