package com.github.seecret1.notification_rabbit_client.publisher;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import com.github.seecret1.notification_rabbit_client.config.NotificationClientProperties;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.Instant;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitNotificationPublisherTest {

    @Test
    void publishesEventUsingConfiguredExchangeAndRoutingKey() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        NotificationClientProperties properties =
                new NotificationClientProperties("bank.notifications.x", "notification.requested.v1");
        RabbitNotificationPublisher publisher = new RabbitNotificationPublisher(rabbitTemplate, properties);
        NotificationRequestedEvent event = new NotificationRequestedEvent(
                "event-1",
                "user-1",
                "user@example.com",
                NotificationType.PAYMENT_COMPLETED,
                "Payment completed",
                "Your payment was completed",
                null,
                Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                Instant.parse("2026-11-29T10:00:00Z")
        );

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                "bank.notifications.x",
                "notification.requested.v1",
                event
        );
    }
}
