package com.github.seecret1.notification_service.config;

import com.github.seecret1.notification_common.enums.NotificationType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.Map;

@Validated
@ConfigurationProperties(prefix = "app.notification")
public record NotificationTemplateProperties(
        @NotEmpty Map<NotificationType, @NotNull @Valid Template> templates
) {

    public record Template(
            @NotBlank String title,
            @NotBlank String body
    ) {
    }
}
