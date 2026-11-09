package com.github.seecret1.order_service.config.feign;

import com.github.seecret1.order_service.config.feign.rest.OfficeServiceClientProperties;
import com.github.seecret1.common.config.feign.BackoffRetryerHelper;
import com.github.seecret1.common.config.feign.FeignClientLoggerInterceptor;
import com.github.seecret1.common.config.feign.FeignRetryProperties;
import com.github.seecret1.common.config.feign.TransientHttpErrorDecoder;
import feign.Logger;
import feign.RequestInterceptor;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties({
        OfficeServiceClientProperties.class,
        FeignRetryProperties.class
})
public class OfficeServiceFeignConfig {

    @Bean
    public Logger feignLogger() {
        return new FeignClientLoggerInterceptor();
    }

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.BASIC;
    }

    @Bean
    public Retryer retryer(FeignRetryProperties properties) {
        return new BackoffRetryerHelper(properties);
    }

    @Bean
    public ErrorDecoder errorDecoder() {
        return new TransientHttpErrorDecoder();
    }

    @Bean
    public RequestInterceptor officeServiceRequestInterceptor(OfficeServiceClientProperties properties) {
        return template -> template.header(properties.getHeaderName(), properties.getApiKey());
    }
}
