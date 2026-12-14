package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.client.UserServiceClient;
import com.github.seecret1.invoice_service.config.notification.NotificationTypeProperties;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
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
public class InvoiceNotificationService {

    private final UserServiceClient userServiceClient;

    private final NotificationPublisher notificationPublisher;

    private final NotificationTypeProperties properties;

    public void sendStatusNotification(Invoice invoice, String action) {

        var userResponse = userServiceClient.findUserById(invoice.getUserId());

        var notification = notification(invoice.getStatus(), action);
        publishAfterCommit(new NotificationRequestedEvent(
                "invoice:" + invoice.getId() + ":" + action.toLowerCase(),
                invoice.getUserId(),
                userResponse.email(),
                notification.type(),
                notification.title(),
                notification.body(),
                Map.of(
                        "invoiceId", invoice.getId(),
                        "invoiceType", invoice.getInvoiceType().name(),
                        "status", invoice.getStatus().name(),
                        "action", action
                ),
                Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                Instant.now()
        ));
    }

    private NotificationTypeProperties.Definition notification(InvoiceStatus status, String action) {
        var types = properties.types();
        if (status == InvoiceStatus.BLOCKED) {
            return types.blocked();
        }
        if (status == InvoiceStatus.FREEZE) {
            return types.frozen();
        }
        return "UNBLOCK".equals(action) ? types.unblocked() : types.unfrozen();
    }

    private void publishAfterCommit(NotificationRequestedEvent event) {
        Runnable publish = () -> {
            try {
                notificationPublisher.publish(event);
            } catch (RuntimeException exception) {
                log.error("Cannot publish invoice notification: eventId={}", event.eventId(), exception);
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
