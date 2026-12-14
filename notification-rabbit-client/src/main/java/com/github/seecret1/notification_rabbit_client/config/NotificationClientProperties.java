package com.github.seecret1.notification_rabbit_client.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "notification.client")
public record NotificationClientProperties(
        @NotBlank String exchange,
        @NotBlank String routingKey
) {
}
