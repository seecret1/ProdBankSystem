package com.github.seecret1.order_service.config.feign;

import com.github.seecret1.order_service.config.feign.rest.OfficeServiceClientProperties;
import feign.RequestInterceptor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@EnableConfigurationProperties(OfficeServiceClientProperties.class)
public class OfficeServiceFeignConfig {

    @Bean
    public RequestInterceptor officeServiceRequestInterceptor(OfficeServiceClientProperties properties) {
        return template -> template.header(properties.getHeaderName(), properties.getApiKey());
    }
}
