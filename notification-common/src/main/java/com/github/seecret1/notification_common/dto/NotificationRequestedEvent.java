package com.github.seecret1.notification_common.dto;

import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

public record NotificationRequestedEvent(

        @NotBlank
        @Size(max = 64)
        String eventId,

        @NotBlank
        @Size(max = 64)
        String userId,

        @Email
        @Size(max = 320)
        String email,

        @NotNull
        NotificationType type,

        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        String body,

        Map<String, String> data,

        @NotEmpty
        Set<@NotNull NotificationChannel> channels,

        @NotNull
        Instant occurredAt
) {
}
