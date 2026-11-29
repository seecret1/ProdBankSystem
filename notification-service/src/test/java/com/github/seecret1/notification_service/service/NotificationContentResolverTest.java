package com.github.seecret1.notification_service.service;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import com.github.seecret1.notification_service.config.NotificationTemplateProperties;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationContentResolverTest {

    private final NotificationContentResolver resolver = new NotificationContentResolver(
            new NotificationTemplateProperties(Map.of(
                    NotificationType.PAYMENT_COMPLETED,
                    new NotificationTemplateProperties.Template(
                            "Платеж выполнен",
                            "Платеж на сумму {amount} {currency} успешно выполнен."
                    )
            ))
    );

    @Test
    void rendersConfiguredTemplate() {
        var content = resolver.resolve(event(
                NotificationType.PAYMENT_COMPLETED,
                null,
                null,
                Map.of("amount", "100.00", "currency", "RUB")
        ));

        assertThat(content.title()).isEqualTo("Платеж выполнен");
        assertThat(content.body()).isEqualTo(
                "Платеж на сумму 100.00 RUB успешно выполнен."
        );
    }

    @Test
    void keepsContentProvidedByProducerForBackwardCompatibility() {
        var content = resolver.resolve(event(
                NotificationType.SYSTEM,
                "Технические работы",
                "Сервис временно недоступен",
                Map.of()
        ));

        assertThat(content.title()).isEqualTo("Технические работы");
        assertThat(content.body()).isEqualTo("Сервис временно недоступен");
    }

    @Test
    void rejectsTemplateWithMissingArgument() {
        assertThatThrownBy(() -> resolver.resolve(event(
                NotificationType.PAYMENT_COMPLETED,
                null,
                null,
                Map.of("amount", "100.00")
        )))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("currency");
    }

    private NotificationRequestedEvent event(
            NotificationType type,
            String title,
            String body,
            Map<String, String> data
    ) {
        return new NotificationRequestedEvent(
                "event-1",
                "user-1",
                null,
                type,
                title,
                body,
                data,
                Set.of(NotificationChannel.IN_APP),
                Instant.parse("2026-11-29T10:00:00Z")
        );
    }
}
