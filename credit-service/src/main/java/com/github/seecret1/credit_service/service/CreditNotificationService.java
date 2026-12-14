package com.github.seecret1.credit_service.service;

import com.github.seecret1.credit_service.client.UserServiceClient;
import com.github.seecret1.credit_service.config.notification.NotificationTypeProperties;
import com.github.seecret1.credit_service.entity.Credit;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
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
public class CreditNotificationService {

    private final UserServiceClient userServiceClient;

    private final NotificationPublisher notificationPublisher;

    private final NotificationTypeProperties properties;

    public void sendStatusNotification(Credit credit) {

        var userResponse = userServiceClient.findUserById(credit.getUserId());

        var notification = notification(credit.getStatus());
        if (notification == null) {
            return;
        }

        publishAfterCommit(new NotificationRequestedEvent(
                "credit:" + credit.getId() + ":" + credit.getStatus().name().toLowerCase(),
                credit.getUserId(),
                userResponse.email(),
                notification.type(),
                notification.title(),
                notification.body(),
                Map.of(
                        "creditId", credit.getId(),
                        "status", credit.getStatus().name(),
                        "amount", credit.getCreditLimit().toPlainString(),
                        "currency", credit.getCurrency()
                ),
                Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                Instant.now()
        ));
    }

    private NotificationTypeProperties.Definition notification(CreditStatus status) {
        var types = properties.types();
        return switch (status) {
            case ACTIVE -> types.approved();
            case REJECTED -> types.rejected();
            case ERROR -> types.error();
            default -> null;
        };
    }

    private void publishAfterCommit(NotificationRequestedEvent event) {
        Runnable publish = () -> {
            try {
                notificationPublisher.publish(event);
            } catch (RuntimeException exception) {
                log.error("Cannot publish credit notification: eventId={}", event.eventId(), exception);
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
