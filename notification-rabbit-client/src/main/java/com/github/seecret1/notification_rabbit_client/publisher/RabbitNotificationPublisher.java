package com.github.seecret1.notification_rabbit_client.publisher;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.notification_rabbit_client.config.NotificationClientProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Objects;

public class RabbitNotificationPublisher implements NotificationPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final NotificationClientProperties properties;

    public RabbitNotificationPublisher(
            RabbitTemplate rabbitTemplate,
            NotificationClientProperties properties
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(NotificationRequestedEvent event) {
        rabbitTemplate.convertAndSend(
                properties.exchange(),
                properties.routingKey(),
                Objects.requireNonNull(event, "event must not be null")
        );
    }
}
