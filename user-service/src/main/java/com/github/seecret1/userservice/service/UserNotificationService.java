package com.github.seecret1.userservice.service;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.userservice.config.notification.NotificationTypeProperties;
import com.github.seecret1.userservice.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserNotificationService {

    private final NotificationPublisher notificationPublisher;
    private final NotificationTypeProperties properties;

    public void sendPasswordChanged(User user) {
        send(user, properties.types().passwordChanged());
    }

    public void sendEmailChanged(User user) {
        send(user, properties.types().emailChanged());
    }

    public void sendPersonalDataUpdated(User user) {
        send(user, properties.types().personalDataUpdated());
    }

    public void sendPhoneNumberChanged(User user) {
        send(user, properties.types().phoneNumberChanged());
    }

    public void sendAccountBlocked(User user) {
        send(user, properties.types().accountBlocked());
    }

    public void sendProfileInactive(User user) {
        send(user, properties.types().profileInactive());
    }

    private void send(User user, NotificationTypeProperties.Definition notification) {
        var event = new NotificationRequestedEvent(
                "user:" + UUID.randomUUID(),
                user.getId(),
                user.getEmail(),
                notification.type(),
                notification.title(),
                notification.body(),
                Map.of("userId", user.getId()),
                Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                Instant.now()
        );
        publishAfterCommit(event);
    }

    private void publishAfterCommit(NotificationRequestedEvent event) {
        Runnable publish = () -> {
            try {
                notificationPublisher.publish(event);
            } catch (RuntimeException exception) {
                log.error("Cannot publish user notification: eventId={}", event.eventId(), exception);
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
