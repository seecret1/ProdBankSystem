package com.github.seecret1.notification_rabbit_client.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.notification_common.publisher.NotificationPublisher;
import com.github.seecret1.notification_rabbit_client.config.NotificationClientProperties;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class NotificationRabbitClientAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NotificationRabbitClientAutoConfiguration.class))
            .withBean(RabbitTemplate.class, () -> mock(RabbitTemplate.class))
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withPropertyValues(
                    "notification.client.exchange=bank.notifications.x",
                    "notification.client.routing-key=notification.requested.v1"
            );

    @Test
    void createsPublisherFromProperties() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(NotificationPublisher.class);
            assertThat(context).hasSingleBean(NotificationClientProperties.class);
            assertThat(context.getBean(NotificationClientProperties.class).exchange())
                    .isEqualTo("bank.notifications.x");
        });
    }
}
