package com.github.seecret1.payment_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.payment_service.config.notification.NotificationTypeProperties;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.transaction.TransactionDto;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;
import com.github.seecret1.payment_service.entity.enums.PaymentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class PaymentNotificationServiceTest {

    private final NotificationPublisher publisher = mock(NotificationPublisher.class);

    private final NotificationTypeProperties notificationTypes = new NotificationTypeProperties(
            new NotificationTypeProperties.Types(
                    definition("PAYMENT_COMPLETED", "Payment completed"),
                    definition("PAYMENT_FAILED", "Payment failed"),
                    definition("PAYMENT_CANCELLED", "Payment cancelled")
            )
    );

    private final PaymentNotificationService service =
            new PaymentNotificationService(publisher, new ObjectMapper(), notificationTypes);

    @Test
    void publishesCompletedPaymentNotification() {
        Instant occurredAt = Instant.parse("2026-11-29T10:00:00Z");
        TransactionMessage message = message(PaymentStatus.COMPLETED, occurredAt);

        service.sendStatusNotification(message);

        ArgumentCaptor<NotificationRequestedEvent> captor =
                ArgumentCaptor.forClass(NotificationRequestedEvent.class);
        verify(publisher).publish(captor.capture());
        NotificationRequestedEvent event = captor.getValue();
        assertThat(event.eventId()).isEqualTo("payment:payment-1:completed");
        assertThat(event.userId()).isEqualTo("user-1");
        assertThat(event.type()).isEqualTo("PAYMENT_COMPLETED");
        assertThat(event.channels()).isEqualTo(Set.of(NotificationChannel.IN_APP));
        assertThat(event.email()).isNull();
        assertThat(event.title()).isEqualTo("Payment completed");
        assertThat(event.body()).isEqualTo("Payment completed body");
        assertThat(event.occurredAt()).isEqualTo(occurredAt);
        assertThat(event.data()).containsEntry("paymentId", "payment-1")
                .containsEntry("amount", "100.00")
                .containsEntry("currency", "RUB")
                .containsEntry("status", "COMPLETED");
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"FAILED", "REJECTED"})
    void publishesFailedPaymentNotification(PaymentStatus status) {
        service.sendStatusNotification(message(status, Instant.parse("2026-11-29T10:00:00Z")));

        ArgumentCaptor<NotificationRequestedEvent> captor =
                ArgumentCaptor.forClass(NotificationRequestedEvent.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("PAYMENT_FAILED");
        assertThat(captor.getValue().eventId()).isEqualTo(
                "payment:payment-1:" + status.name().toLowerCase()
        );
    }

    @Test
    void publishesCancelledPaymentNotification() {
        service.sendStatusNotification(message(
                PaymentStatus.CANCELLED,
                Instant.parse("2026-11-29T10:00:00Z")
        ));

        ArgumentCaptor<NotificationRequestedEvent> captor =
                ArgumentCaptor.forClass(NotificationRequestedEvent.class);
        verify(publisher).publish(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo("PAYMENT_CANCELLED");
        assertThat(captor.getValue().eventId()).isEqualTo("payment:payment-1:cancelled");
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {
            "CREATED", "AWAITING_CONFIRMATION", "CONFIRMED", "PROCESSING"
    })
    void ignoresNonFinalPaymentStatus(PaymentStatus status) {
        service.sendStatusNotification(message(status, Instant.parse("2026-11-29T10:00:00Z")));

        verifyNoInteractions(publisher);
    }

    private TransactionMessage message(PaymentStatus status, Instant timestamp) {
        return TransactionMessage.builder()
                .traceId("trace-1")
                .userId("user-1")
                .amount(new BigDecimal("100.00"))
                .currency("RUB")
                .paymentType(PaymentType.TRANSFER)
                .status(status)
                .data(new TransactionDto(
                        "transaction-1",
                        "user-1",
                        "payment-1",
                        "source-1",
                        "destination-1",
                        new BigDecimal("100.00"),
                        "RUB",
                        null,
                        null
                ))
                .timestamp(timestamp)
                .build();
    }

    private NotificationTypeProperties.Definition definition(String type, String title) {
        return new NotificationTypeProperties.Definition(type, title, title + " body");
    }
}
