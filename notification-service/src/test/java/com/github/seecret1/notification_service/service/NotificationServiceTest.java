package com.github.seecret1.notification_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import com.github.seecret1.notification_service.entity.Notification;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_service.dto.NotificationContent;
import com.github.seecret1.notification_service.repository.DeliveryOutboxRepository;
import com.github.seecret1.notification_service.repository.EmailDeliveryRepository;
import com.github.seecret1.notification_service.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock NotificationRepository notificationRepository;
    @Mock EmailDeliveryRepository emailDeliveryRepository;
    @Mock DeliveryOutboxRepository outboxRepository;
    @Spy ObjectMapper objectMapper = new ObjectMapper();
    @Mock Clock clock;
    @Mock NotificationContentResolver contentResolver;
    @InjectMocks
    NotificationService service;

    @Test
    void createsInAppNotificationIdempotently() {
        String eventId = "event-1";
        NotificationRequestedEvent event = new NotificationRequestedEvent(
                eventId, "user-1", null, NotificationType.SYSTEM,
                "Title", "Body", Map.of("url", "/home"),
                Set.of(NotificationChannel.IN_APP), Instant.now()
        );
        when(notificationRepository.findByEventId(eventId)).thenReturn(Optional.empty());
        when(clock.instant()).thenReturn(Instant.parse("2026-11-25T12:00:00Z"));
        when(contentResolver.resolve(event)).thenReturn(new NotificationContent("Title", "Body"));
        when(notificationRepository.save(any())).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            notification.setId("notification-1");
            return notification;
        });

        var result = service.create(event);

        assertThat(result.created()).isTrue();
        assertThat(result.notification().title()).isEqualTo("Title");
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getEventId()).isEqualTo(eventId);
        assertThat(captor.getValue().getId()).isEqualTo("notification-1");
        verify(emailDeliveryRepository, never()).save(any());
        verify(outboxRepository, never()).save(any());
    }
}
