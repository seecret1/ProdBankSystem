package com.github.seecret1.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitNotificationConfig {

    public static final String EVENTS_EXCHANGE = "bank.notifications.x";
    public static final String EVENTS_QUEUE = "notification-service.commands.q";
    public static final String EVENTS_ROUTING_KEY = "notification.requested.v1";
    public static final String EVENTS_DLX = "bank.notifications.dlx";
    public static final String EVENTS_DLQ = "notification-service.commands.dlq";
    public static final String EVENTS_DLQ_KEY = "notification.requested.dead";

    public static final String DELIVERY_EXCHANGE = "notification.delivery.x";
    public static final String EMAIL_QUEUE = "notification-service.email.q";
    public static final String EMAIL_ROUTING_KEY = "delivery.email.v1";
    public static final String DELIVERY_DLX = "notification.delivery.dlx";
    public static final String EMAIL_DLQ = "notification-service.email.dlq";
    public static final String EMAIL_DLQ_KEY = "delivery.email.dead";

    @Bean
    TopicExchange notificationEventsExchange() {
        return ExchangeBuilder.topicExchange(EVENTS_EXCHANGE).durable(true).build();
    }

    @Bean
    TopicExchange notificationEventsDlx() {
        return ExchangeBuilder.topicExchange(EVENTS_DLX).durable(true).build();
    }

    @Bean
    Queue notificationEventsQueue() {
        return QueueBuilder.durable(EVENTS_QUEUE)
                .deadLetterExchange(EVENTS_DLX)
                .deadLetterRoutingKey(EVENTS_DLQ_KEY)
                .build();
    }

    @Bean
    Queue notificationEventsDlq() {
        return QueueBuilder.durable(EVENTS_DLQ).build();
    }

    @Bean
    Binding notificationEventsBinding() {
        return BindingBuilder.bind(notificationEventsQueue())
                .to(notificationEventsExchange())
                .with(EVENTS_ROUTING_KEY);
    }

    @Bean
    Binding notificationEventsDlqBinding() {
        return BindingBuilder.bind(notificationEventsDlq())
                .to(notificationEventsDlx())
                .with(EVENTS_DLQ_KEY);
    }

    @Bean
    DirectExchange deliveryExchange() {
        return ExchangeBuilder.directExchange(DELIVERY_EXCHANGE).durable(true).build();
    }

    @Bean
    DirectExchange deliveryDlx() {
        return ExchangeBuilder.directExchange(DELIVERY_DLX).durable(true).build();
    }

    @Bean
    Queue emailQueue() {
        return QueueBuilder.durable(EMAIL_QUEUE)
                .deadLetterExchange(DELIVERY_DLX)
                .deadLetterRoutingKey(EMAIL_DLQ_KEY)
                .build();
    }

    @Bean
    Queue emailDlq() {
        return QueueBuilder.durable(EMAIL_DLQ).build();
    }

    @Bean
    Binding emailBinding() {
        return BindingBuilder.bind(emailQueue())
                .to(deliveryExchange())
                .with(EMAIL_ROUTING_KEY);
    }

    @Bean
    Binding emailDlqBinding() {
        return BindingBuilder.bind(emailDlq())
                .to(deliveryDlx())
                .with(EMAIL_DLQ_KEY);
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
