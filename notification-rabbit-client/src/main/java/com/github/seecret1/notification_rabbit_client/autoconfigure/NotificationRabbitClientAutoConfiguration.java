package com.github.seecret1.notification_rabbit_client.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.notification_rabbit_client.config.NotificationClientProperties;
import com.github.seecret1.notification_rabbit_client.publisher.RabbitNotificationPublisher;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(RabbitTemplate.class)
@EnableConfigurationProperties(NotificationClientProperties.class)
public class NotificationRabbitClientAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(NotificationPublisher.class)
    NotificationPublisher notificationPublisher(
            RabbitTemplate rabbitTemplate,
            NotificationClientProperties properties
    ) {
        return new RabbitNotificationPublisher(rabbitTemplate, properties);
    }

    @Bean
    @ConditionalOnMissingBean(MessageConverter.class)
    MessageConverter notificationMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
