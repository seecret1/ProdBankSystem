package com.github.seecret1.order_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.order_service.config.kafka.KafkaConfig;
import com.github.seecret1.order_service.config.kafka.KafkaSslConfig;
import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.config.kafka.properties.RetryProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DeliveryKafkaConfigurationTest {
    @Test
    void deliveryListenerUsesBaseMessageConsumer() {
        try (var context = new AnnotationConfigApplicationContext()) {
            var properties = new KafkaProperties();
            properties.setBootstrapServers("localhost:9092");
            properties.setGroupId("orders");
            properties.setRetryGroupId("orders-retry");
            properties.setDltGroupId("orders-dlt");
            properties.setMaxPullRecords(10);
            properties.setPartitions(1);
            properties.setReplicas(1);
            properties.setRetryTopic("retry-orders");
            properties.setDltTopic("orders.DLT");
            properties.setTranslateTopic("translate-orders");
            properties.setCreditsTopic("credits");
            properties.setCardsTopic("cards");
            properties.setResponseTopic("response-orders");
            properties.setOrdersUpdateCard("orders-update-card");
            properties.setOrdersDebit("orders-debit");
            var retry = new RetryProperties();
            retry.setDelay(1000L);
            retry.setMaxAttempts(3);
            retry.setMultiplier(2);
            retry.setMaxInterval(10000L);
            context.registerBean(KafkaProperties.class, () -> properties);
            context.registerBean(RetryProperties.class, () -> retry);
            context.registerBean(KafkaSslConfig.class, () -> mock(KafkaSslConfig.class));
            context.registerBean(ObjectMapper.class, () -> new ObjectMapper().findAndRegisterModules());
            context.register(KafkaConfig.class);
            context.refresh();
            var factory = context.getBean("deliveryResultKafkaListenerContainerFactory",
                    ConcurrentKafkaListenerContainerFactory.class);
            assertThat(factory.getConsumerFactory()).isSameAs(context.getBean("consumerBaseMessageFactory"));
            var deserializer = factory.getConsumerFactory().getValueDeserializer();
            for (String status : new String[]{"SUCCESS", "REJECTED"}) {
                String json = """
                        {"traceId":"trace","orderId":"order","userId":"user",
                         "productId":"delivery","status":"%s","message":"Delivery result",
                         "timestamp":"2026-10-14T00:00:00Z"}
                        """.formatted(status);
                var headers = new RecordHeaders();
                headers.add("__TypeId__", "com.github.seecret1.delivery_service.dto.BaseMessage"
                        .getBytes(StandardCharsets.UTF_8));
                var message = (BaseMessage) deserializer.deserialize("delivery-results", headers,
                        json.getBytes(StandardCharsets.UTF_8));
                assertThat(message).isNotNull();
                assertThat(message.getProductId()).isEqualTo("delivery");
                assertThat(message.getStatus()).isEqualTo(OrderStatus.valueOf(status));
                assertThat(message.getMessage()).isEqualTo("Delivery result");
                assertThat(message.getData()).isNull();
            }
        }
    }
}
