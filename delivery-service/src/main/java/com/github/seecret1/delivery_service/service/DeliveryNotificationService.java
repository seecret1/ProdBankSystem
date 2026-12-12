package com.github.seecret1.delivery_service.service;

import com.github.seecret1.delivery_service.config.notification.NotificationTypeProperties;
import com.github.seecret1.delivery_service.entity.CardDelivery;
import com.github.seecret1.delivery_service.entity.enums.DeliveryStatus;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryNotificationService {

    private final NotificationPublisher notificationPublisher;
    private final NotificationTypeProperties properties;

    public void sendStatusNotification(CardDelivery delivery) {
        var notification = notification(delivery.getStatus());
        if (notification == null) {
            return;
        }

        publishAfterCommit(new NotificationRequestedEvent(
                "delivery:" + delivery.getId() + ":" + delivery.getStatus().name().toLowerCase(),
                delivery.getRecipient().getUserId(),
                null,
                notification.type(),
                notification.title(),
                notification.body(),
                Map.of(
                        "deliveryId", delivery.getId(),
                        "orderId", delivery.getOrderId(),
                        "status", delivery.getStatus().name()
                ),
                Set.of(NotificationChannel.IN_APP),
                Instant.now()
        ));
    }

    private NotificationTypeProperties.Definition notification(DeliveryStatus status) {
        var types = properties.types();
        return switch (status) {
            case ASSIGNED -> types.assigned();
            case IN_TRANSIT -> types.inTransit();
            case DELIVERED -> types.delivered();
            case FAILED -> types.failed();
            case CANCELLED -> types.cancelled();
            case NOT_COURIER -> types.courierUnavailable();
            default -> null;
        };
    }

    private void publishAfterCommit(NotificationRequestedEvent event) {
        Runnable publish = () -> {
            try {
                notificationPublisher.publish(event);
            } catch (RuntimeException exception) {
                log.error("Cannot publish delivery notification: eventId={}", event.eventId(), exception);
            }
        };
        if (TransactionSynchronizationManager.isActualTransactionActive()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish.run();
                }
            });
        } else {
            publish.run();
        }
    }
}
