package com.github.seecret1.payment_service.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "card-service.client")
public record CardServiceClientProperties(
        @NotBlank String apiKey,
        @NotBlank String headerName
) {
}
