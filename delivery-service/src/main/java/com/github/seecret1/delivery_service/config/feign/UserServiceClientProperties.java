package com.github.seecret1.delivery_service.config.feign;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "user-service.client")
public record UserServiceClientProperties(

        @NotBlank
        String apiKey,

        @NotBlank
        String headerName

) { }
