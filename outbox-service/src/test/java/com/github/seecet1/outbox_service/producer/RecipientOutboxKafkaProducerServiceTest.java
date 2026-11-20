package com.github.seecet1.outbox_service.producer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.producer.impl.RecipientOutboxKafkaProducerServiceImpl;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecipientOutboxKafkaProducerServiceTest {

    @Test
    void sendsStoredJsonToStoredTopicUsingAggregateKey() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
        when(kafkaTemplate.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        RecipientOutbox event = RecipientOutbox.builder()
                .id("event-1")
                .aggregateKey("user-1:RUB")
                .topic("recipient-primary-invoices")
                .payload("{\"eventId\":\"event-1\",\"version\":7}")
                .build();

        var results = new RecipientOutboxKafkaProducerServiceImpl(
                new ObjectMapper(), kafkaTemplate
        ).sendBatch(List.of(event));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<ProducerRecord<String, Object>> captor =
                ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafkaTemplate).send(captor.capture());
        assertThat(captor.getValue().topic()).isEqualTo(event.getTopic());
        assertThat(captor.getValue().key()).isEqualTo(event.getAggregateKey());
        JsonNode payload = (JsonNode) captor.getValue().value();
        assertThat(payload.get("version").asLong()).isEqualTo(7L);
        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.outboxId()).isEqualTo(event.getId());
            assertThat(result.success()).isTrue();
        });
    }
}
