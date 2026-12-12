package com.github.seecret1.notification_service.config;

import lombok.RequiredArgsConstructor;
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
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(RabbitNotificationProperties.class)
public class RabbitNotificationConfig {

    private final RabbitNotificationProperties properties;

    @Bean
    TopicExchange notificationEventsExchange() {
        return ExchangeBuilder.topicExchange(properties.events().exchange()).durable(true).build();
    }

    @Bean
    TopicExchange notificationEventsDlx() {
        return ExchangeBuilder.topicExchange(properties.events().deadLetterExchange()).durable(true).build();
    }

    @Bean
    Queue notificationEventsQueue() {
        return QueueBuilder.durable(properties.events().queue())
                .deadLetterExchange(properties.events().deadLetterExchange())
                .deadLetterRoutingKey(properties.events().deadLetterRoutingKey())
                .build();
    }

    @Bean
    Queue notificationEventsDlq() {
        return QueueBuilder.durable(properties.events().deadLetterQueue()).build();
    }

    @Bean
    Binding notificationEventsBinding() {
        return BindingBuilder.bind(notificationEventsQueue())
                .to(notificationEventsExchange())
                .with(properties.events().routingKey());
    }

    @Bean
    Binding notificationEventsDlqBinding() {
        return BindingBuilder.bind(notificationEventsDlq())
                .to(notificationEventsDlx())
                .with(properties.events().deadLetterRoutingKey());
    }

    @Bean
    DirectExchange deliveryExchange() {
        return ExchangeBuilder.directExchange(properties.delivery().exchange()).durable(true).build();
    }

    @Bean
    DirectExchange deliveryDlx() {
        return ExchangeBuilder.directExchange(properties.delivery().deadLetterExchange()).durable(true).build();
    }

    @Bean
    Queue emailQueue() {
        return QueueBuilder.durable(properties.delivery().emailQueue())
                .deadLetterExchange(properties.delivery().deadLetterExchange())
                .deadLetterRoutingKey(properties.delivery().emailDeadLetterRoutingKey())
                .build();
    }

    @Bean
    Queue emailDlq() {
        return QueueBuilder.durable(properties.delivery().emailDeadLetterQueue()).build();
    }

    @Bean
    Binding emailBinding() {
        return BindingBuilder.bind(emailQueue())
                .to(deliveryExchange())
                .with(properties.delivery().emailRoutingKey());
    }

    @Bean
    Binding emailDlqBinding() {
        return BindingBuilder.bind(emailDlq())
                .to(deliveryDlx())
                .with(properties.delivery().emailDeadLetterRoutingKey());
    }

    @Bean
    MessageConverter rabbitMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
