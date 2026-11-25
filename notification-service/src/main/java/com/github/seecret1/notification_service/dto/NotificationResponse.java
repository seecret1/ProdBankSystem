package com.github.seecret1.notification_service.dto;

import com.github.seecret1.notification_service.entity.enums.NotificationType;
import com.github.seecret1.notification_service.entity.Notification;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;

public record NotificationResponse(

        String id,

        NotificationType type,

        String title,

        String body,

        Map<String, String> data,

        Instant readAt,

        Instant createdAt

) {
    public static NotificationResponse from(Notification notification, ObjectMapper objectMapper) {
        try {
            Map<String, String> data = objectMapper.readValue(
                    notification.getPayload(),
                    new TypeReference<>() { }
            );
            return new NotificationResponse(
                    notification.getId(),
                    notification.getType(),
                    notification.getTitle(),
                    notification.getBody(),
                    data,
                    notification.getReadAt(),
                    notification.getCreatedAt()
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Cannot deserialize notification payload", exception);
        }
    }
}
