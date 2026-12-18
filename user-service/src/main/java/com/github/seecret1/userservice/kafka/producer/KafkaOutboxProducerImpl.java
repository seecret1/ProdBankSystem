package com.github.seecret1.userservice.kafka.producer;

import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import com.github.seecret1.userservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.userservice.dto.outbox.RecipientUserEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaOutboxProducerImpl implements KafkaOutboxProducer {

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, RecipientUserEvent> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    @Override
    public CompletableFuture<SendResult<String, RecipientUserEvent>> send(RecipientUserEvent event) {
        loggingMessage(event);
        var record = getRecord(kafkaProperties.getRecipientUsersTopic(), event);
        return kafkaProducerDecorator.send(kafkaTemplate, record);
    }

    private ProducerRecord<String, RecipientUserEvent> getRecord(String topic, RecipientUserEvent message) {
        return new ProducerRecord<>(topic, message.eventId(), message);
    }

    private static void loggingMessage(RecipientUserEvent message) {
        log.debug("Order message: eventId={}, userId={}, version={}, occurredAt={}",
                message.eventId(), message.userId(), message.version(), message.occurredAt());
    }
}
