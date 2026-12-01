package com.github.seecret1.payment_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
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

    public void sendStatusNotification(TransactionMessage message) {
        NotificationType type = notificationType(message.getStatus());
        if (type == null) {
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
                    type,
                    null,
                    null,
                    eventData(paymentId, message),
                    Set.of(NotificationChannel.IN_APP),
                    message.getTimestamp() == null ? Instant.now() : message.getTimestamp()
                )
        );
    }

    private NotificationType notificationType(PaymentStatus status) {
        if (status == PaymentStatus.COMPLETED) {
            return NotificationType.PAYMENT_COMPLETED;
        }
        if (status == PaymentStatus.FAILED || status == PaymentStatus.REJECTED) {
            return NotificationType.PAYMENT_FAILED;
        }

        //TODO: добавить отправку при CANCELLED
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
