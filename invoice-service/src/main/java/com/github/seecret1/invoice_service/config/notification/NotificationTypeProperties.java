package com.github.seecret1.invoice_service.config.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.notification")
public record NotificationTypeProperties(
        @NotNull @Valid Types types
) {

    public record Types(
            @NotNull @Valid Definition blocked,
            @NotNull @Valid Definition frozen,
            @NotNull @Valid Definition unblocked,
            @NotNull @Valid Definition unfrozen
    ) {
    }

    public record Definition(
            @NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]*") String type,
            @NotBlank String title,
            @NotBlank String body
    ) {
    }
}
