package com.github.seecret1.notification_service.dto;

import com.github.seecret1.notification_service.entity.enums.NotificationChannel;
import com.github.seecret1.notification_service.entity.enums.NotificationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

public record NotificationRequestedEvent(

        @NotBlank
        String eventId,

        @NotBlank
        String userId,

        @Email
        String email,

        @NotNull
        NotificationType type,

        @NotBlank
        String title,

        @NotBlank
        String body,

        Map<String, String> data,

        @NotEmpty
        Set<NotificationChannel> channels,

        @NotNull
        Instant occurredAt
) {
}
