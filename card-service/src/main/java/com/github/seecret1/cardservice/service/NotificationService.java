package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.client.UserServiceClient;
import com.github.seecret1.cardservice.config.notification.NotificationTypeProperties;
import com.github.seecret1.cardservice.dto.order.OrderStatus;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.enums.NotificationChannel;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationPublisher notificationPublisher;

    private final UserServiceClient userServiceClient;

    private final NotificationTypeProperties notificationTypeProperties;

    public void sendNotification(BaseMessage message) {

        var notificationInfo = notification(message.getStatus());

        if (notificationInfo == null) {
            return;
        }

        var personInfo = userServiceClient.findUserById(message.getUserId());

        notificationPublisher.publish(
                new NotificationRequestedEvent(
                        eventId(message.getOrderId(), message.getStatus()),
                        message.getUserId(),
                        personInfo.email(),
                        notificationInfo.type(),
                        notificationInfo.title(),
                        notificationInfo.body(),
                        Map.of("cardId", message.getProductId()),
                        Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL),
                        message.getTimestamp() == null ? Instant.now() : message.getTimestamp()
                )
        );
    }

    private String eventId(String orderId, OrderStatus status) {
        return "order:" + orderId + ":" + status.name().toLowerCase();
    }



    private NotificationTypeProperties.Definition notification(OrderStatus status) {
        var types = notificationTypeProperties.types();
        return switch (status) {
            case SUCCESS -> types.orderCompleted();
            case REJECTED -> types.orderRejected();
            case ERROR -> types.systemError();
            default -> null;
        };
    }
}
