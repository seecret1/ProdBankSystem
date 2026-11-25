package com.github.seecret1.notification_service.messaging;

import com.github.seecret1.notification_service.config.RabbitNotificationConfig;
import com.github.seecret1.notification_service.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_service.entity.enums.NotificationChannel;
import com.github.seecret1.notification_service.service.NotificationService;
import com.github.seecret1.notification_service.service.WebSocketNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Validated
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;

    private final WebSocketNotificationService webSocketService;

    @RabbitListener(queues = RabbitNotificationConfig.EVENTS_QUEUE)
    public void consume(@Valid NotificationRequestedEvent event) {
        var result = notificationService.create(event);
        if (result.created() && event.channels().contains(NotificationChannel.IN_APP)) {
            webSocketService.send(event.userId(), result.notification());
        }
    }
}
