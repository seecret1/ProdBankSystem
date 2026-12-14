package com.github.seecret1.cardservice.kafka;

import com.github.seecret1.cardservice.config.JacksonConfig;
import com.github.seecret1.cardservice.config.kafka.KafkaConfig;
import com.github.seecret1.cardservice.config.kafka.KafkaSslConfig;
import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.config.kafka.properties.RetryProperties;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.cardservice.service.CardService;
import com.github.seecret1.cardservice.service.NotificationService;
import com.github.seecret1.cardservice.service.processing.OrderProcessingServiceImpl;
import com.github.seecret1.kafka_common.KafkaCommonProperties;
import com.github.seecret1.kafka_common.KafkaProducerSettings;
import com.github.seecret1.kafka_common.KafkaTopicFactory;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class OrderResponseContractTest {
    private final JacksonConfig jackson = new JacksonConfig();

    private KafkaConfig config() {
        var ssl = mock(KafkaSslConfig.class);
        when(ssl.getSslConfigs()).thenReturn(Map.of());
        var properties = new KafkaProperties();
        properties.setBootstrapServers("localhost:9092");
        properties.setGroupId("contract-test");
        properties.setMaxPollRecords(10);
        var commonProperties = new KafkaCommonProperties();
        return new KafkaConfig(
                properties,
                new RetryProperties(),
                ssl,
                jackson.objectMapper(),
                new KafkaTopicFactory(commonProperties),
                new KafkaProducerSettings(commonProperties)
        );
    }

    private byte[] response() {
        return """
                {"traceId":"trace", "author":"DEBIT", "orderId":"order", "userId":"user",
                 "productId":"card", "status":"SUCCESS",
                 "data":{"invoiceId":"invoice", "createdAt":"2026-10-09T19:21:10Z"},
                 "message":"Successfully created invoice", "timestamp":"2026-10-09T19:21:10Z"}
                """.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void acceptsOrderServiceResponseAndActivatesCard() {
        var factory = (DefaultKafkaConsumerFactory<String, BaseMessage>) config().consumerFactory();
        var headers = new RecordHeaders();
        headers.add("__TypeId__", "com.github.seecret1.order_service.dto.BaseMessage".getBytes(StandardCharsets.UTF_8));
        var message = factory.getValueDeserializer().deserialize("cards", headers, response());
        assertThat(message).isNotNull();
        assertThat(message.getAuthor()).isEqualTo("DEBIT");
        var cards = mock(CardService.class);
        var notifications = mock(NotificationService.class);
        new OrderProcessingServiceImpl(notifications, cards, jackson.objectMapper()).orderProcessing(message);
        verify(cards).activateCard("card", "invoice");
    }

    @Test
    void recoveryPreservesRawBytesInsteadOfEncodingThemAsBase64() {
        var serializer = config().orderProducerFactory().getValueSerializer();
        byte[] original = response();
        assertThat(serializer.serialize("cards-retry", original)).isEqualTo(original);
        byte[] invalid = "not-json".getBytes(StandardCharsets.UTF_8);
        assertThat(serializer.serialize("cards.DLT", invalid)).isEqualTo(invalid);
    }

    @Test
    void recoveryAlsoSerializesParsedMessages() throws Exception {
        var mapper = jackson.objectMapper();
        var original = mapper.readValue(response(), BaseMessage.class);
        byte[] serialized = config().orderProducerFactory().getValueSerializer().serialize("cards-retry", original);
        assertThat(mapper.readValue(serialized, BaseMessage.class)).isEqualTo(original);
    }
}
