package com.github.seecret1.notification_service.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "app.notification")
public record NotificationTemplateProperties(
        Map<String, @NotNull @Valid Template> templates
) {

    public NotificationTemplateProperties {
        templates = templates == null ? Map.of() : Map.copyOf(templates);
    }

    public record Template(
            @NotBlank String title,
            @NotBlank String body
    ) {
    }
}
