package com.github.seecret1.notification_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_service.dto.CreateNotificationResult;
import com.github.seecret1.notification_service.dto.NotificationResponse;
import com.github.seecret1.notification_service.entity.enums.MessageDeliveryStatus;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_service.entity.enums.OutboxStatus;
import com.github.seecret1.notification_service.entity.DeliveryOutbox;
import com.github.seecret1.notification_service.entity.EmailDelivery;
import com.github.seecret1.notification_service.entity.Notification;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_service.exception.NotificationNotFoundException;
import com.github.seecret1.notification_service.repository.DeliveryOutboxRepository;
import com.github.seecret1.notification_service.repository.EmailDeliveryRepository;
import com.github.seecret1.notification_service.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final EmailDeliveryRepository emailDeliveryRepository;

    private final DeliveryOutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    private final Clock clock;

    private final NotificationContentResolver contentResolver;

    @Transactional
    public CreateNotificationResult create(NotificationRequestedEvent event) {
        return notificationRepository.findByEventId(event.eventId())
                .map(notification -> new CreateNotificationResult(
                        NotificationResponse.from(notification, objectMapper),
                        false
                ))
                .orElseGet(() -> new CreateNotificationResult(createNew(event), true));
    }

    private NotificationResponse createNew(NotificationRequestedEvent event) {
        Instant now = clock.instant();
        var content = contentResolver.resolve(event);
        Notification notification = notificationRepository.save(
                Notification.builder()
                        .eventId(event.eventId())
                        .userId(event.userId())
                        .type(event.type())
                        .title(content.title())
                        .body(content.body())
                        .payload(writePayload(event.data()))
                        .createdAt(now)
                        .build()
        );

        if (event.channels().contains(NotificationChannel.EMAIL)) {
            if (event.email() == null || event.email().isBlank()) {
                throw new IllegalArgumentException("Email channel requires recipient email");
            }
            var emailDelivery = emailDeliveryRepository.save(
                    EmailDelivery.builder()
                            .notificationId(notification.getId())
                            .recipient(event.email())
                            .subject(content.title())
                            .body(content.body())
                            .status(MessageDeliveryStatus.PENDING)
                            .createdAt(now)
                            .build()
            );
            outboxRepository.save(
                    DeliveryOutbox.builder()
                            .id(notification.getId())
                            .deliveryId(emailDelivery.getId())
                            .status(OutboxStatus.PENDING)
                            .createdAt(now)
                            .build()
            );
        }

        NotificationResponse response = NotificationResponse.from(notification, objectMapper);
        return response;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> findForUser(String userId, Pageable pageable) {
        return notificationRepository.findAllByUserId(userId, pageable)
                .map(notification -> NotificationResponse.from(notification, objectMapper));
    }

    @Transactional(readOnly = true)
    public long unreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markRead(String userId, String id) {
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotificationNotFoundException(id));
        notification.markRead(clock.instant());
        return NotificationResponse.from(notification, objectMapper);
    }

    @Transactional
    public int markAllRead(String userId) {
        return notificationRepository.markAllRead(userId, clock.instant());
    }

    private String writePayload(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data == null ? Map.of() : data);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Cannot serialize notification payload", exception);
        }
    }
}
