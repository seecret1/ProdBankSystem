package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.client.UserServiceClient;
import com.github.seecret1.cardservice.dto.order.OrderStatus;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.enums.NotificationType;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationPublisher notificationPublisher;

    private final UserServiceClient userServiceClient;

    public void sendNotification(BaseMessage message) {

        var notificationType = notificationType(message.getStatus());

        if (notificationType == null) {
            return;
        }

        var personInfo = userServiceClient.findUserById(message.getUserId());

        notificationPublisher.publish(
                new NotificationRequestedEvent(
                        eventId(message.getOrderId(), message.getStatus()),
                        message.getUserId(),
                        personInfo.email(),
                        notificationType,
                        null,
                        null,
                        null, //TODO: передать сообщение
                        Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                        message.getTimestamp() == null ? Instant.now() : message.getTimestamp()
                )
        );
    }

    private String eventId(String orderId, OrderStatus status) {
        return "order:" + orderId + ":" + status.name().toLowerCase();
    }

    private NotificationType notificationType(OrderStatus status) {
        return switch (status) {
            case SUCCESS -> NotificationType.ORDER_COMPLETED;
            case REJECTED -> NotificationType.ORDER_REJECTED;
            case ERROR -> NotificationType.SYSTEM_ERROR;
            default -> null;
        };
    }
}
