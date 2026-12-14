package com.github.seecret1.notification_service.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.rabbit")
public record RabbitNotificationProperties(

        @Valid
        @NotNull
        Events events,

        @Valid
        @NotNull
        Delivery delivery
) {

    public record Events(

            @NotBlank
            String exchange,

            @NotBlank
            String queue,

            @NotBlank
            String routingKey,

            @NotBlank
            String deadLetterExchange,

            @NotBlank
            String deadLetterQueue,

            @NotBlank
            String deadLetterRoutingKey
    ) {
    }

    public record Delivery(

            @NotBlank
            String exchange,

            @NotBlank
            String emailQueue,

            @NotBlank
            String emailRoutingKey,

            @NotBlank
            String deadLetterExchange,

            @NotBlank
            String emailDeadLetterQueue,

            @NotBlank
            String emailDeadLetterRoutingKey
    ) {
    }
}
