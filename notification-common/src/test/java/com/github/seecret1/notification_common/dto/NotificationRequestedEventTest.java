package com.github.seecret1.notification_common.dto;

import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationRequestedEventTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidEvent() {
        var event = new NotificationRequestedEvent(
                "payment:123:COMPLETED",
                "user-1",
                "user@example.com",
                NotificationType.PAYMENT_COMPLETED,
                "Payment completed",
                "Payment was completed successfully",
                Map.of("paymentId", "123"),
                Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                Instant.parse("2026-11-29T10:00:00Z")
        );

        assertThat(validator.validate(event)).isEmpty();
    }

    @Test
    void rejectsMissingRequiredFieldsAndInvalidEmail() {
        var event = new NotificationRequestedEvent(
                "",
                "",
                "not-an-email",
                null,
                "",
                "",
                Map.of(),
                Set.of(),
                null
        );

        assertThat(validator.validate(event)).hasSize(6);
    }
}
