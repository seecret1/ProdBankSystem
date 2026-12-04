package com.github.seecret1.notification_service.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailOutboxPublisher {

    private final NotificationPublisherService notificationPublisherService;

    @Scheduled(fixedDelayString = "${app.notification.outbox-delay:1000}")
    public void publishPending() {
        notificationPublisherService.publishPending();
    }
}
