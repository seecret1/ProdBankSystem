package com.github.seecret1.cardservice.config;

import com.github.seecret1.common.config.InternalApiKeyProperties;
import com.github.seecret1.common.security.InternalApiKeyFilter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(InternalApiKeyProperties.class)
public class InternalApiKeyFilterConfig {

    @Bean
    public FilterRegistrationBean<InternalApiKeyFilter> internalApiKeyFilter(
            InternalApiKeyProperties properties
    ) {
        var registration = new FilterRegistrationBean<InternalApiKeyFilter>();
        registration.setFilter(new InternalApiKeyFilter(properties));
        registration.addUrlPatterns(
                "/api/v1/internal/cards/authorizations/consume",
                "/api/v1/internal/cards/recipients/resolve"
        );
        return registration;
    }
}
