package com.github.seecret1.payment_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.payment_service.config.notification.NotificationTypeProperties;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.transaction.TransactionDto;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PaymentNotificationService {

    private final NotificationPublisher notificationPublisher;

    private final ObjectMapper objectMapper;

    private final NotificationTypeProperties notificationTypeProperties;

    public void sendStatusNotification(TransactionMessage message) {
        var notification = notification(message.getStatus());
        if (notification == null) {
            return;
        }

        TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
        String paymentId = transaction.paymentId();
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Payment id is required for notification");
        }

        notificationPublisher.publish(
                new NotificationRequestedEvent(
                    eventId(paymentId, message.getStatus()),
                    message.getUserId(),
                    null,
                    notification.type(),
                    notification.title(),
                    notification.body(),
                    eventData(paymentId, message),
                    Set.of(NotificationChannel.IN_APP),
                    message.getTimestamp() == null ? Instant.now() : message.getTimestamp()
                )
        );
    }

    private NotificationTypeProperties.Definition notification(PaymentStatus status) {
        var types = notificationTypeProperties.types();
        if (status == PaymentStatus.COMPLETED) {
            return types.completed();
        }
        if (status == PaymentStatus.FAILED || status == PaymentStatus.REJECTED) {
            return types.failed();
        }
        if (status == PaymentStatus.CANCELLED) {
            return types.cancelled();
        }

        return null;
    }

    private String eventId(String paymentId, PaymentStatus status) {
        return "payment:" + paymentId + ":" + status.name().toLowerCase();
    }

    private Map<String, String> eventData(String paymentId, TransactionMessage message) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("paymentId", paymentId);
        data.put("status", message.getStatus().name());
        if (message.getAmount() != null) {
            data.put("amount", message.getAmount().toPlainString());
        }
        if (message.getCurrency() != null) {
            data.put("currency", message.getCurrency());
        }
        return data;
    }
}
