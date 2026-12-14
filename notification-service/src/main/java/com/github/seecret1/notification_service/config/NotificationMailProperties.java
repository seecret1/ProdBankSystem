package com.github.seecret1.notification_service.config;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.notification.mail")
public record NotificationMailProperties(
        @NotBlank @Email String from
) {
}
