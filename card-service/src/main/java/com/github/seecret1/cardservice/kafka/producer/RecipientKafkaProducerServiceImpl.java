package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecipientKafkaProducerServiceImpl implements RecipientKafkaProducerService {

    private final KafkaProperties kafkaProperties;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    private final KafkaTemplate<String, RecipientCardEvent> kafkaTemplate;

    @Override
    public CompletableFuture<SendResult<String, RecipientCardEvent>> send(
            RecipientCardEvent event
    ) {
        var record = new ProducerRecord<>(kafkaProperties.getRecipientCardsTopic(), event.eventId(), event);
        return kafkaProducerDecorator.send(kafkaTemplate, record);
    }

    private ProducerRecord<String, RecipientCardEvent> getRecord(String topic, RecipientCardEvent message) {
        return new ProducerRecord<>(topic, message.eventId(), message);
    }

    private static void loggingMessage(RecipientCardEvent message) {
        log.debug("Order message: eventId={}, cardId={}, version={}, occurredAt={}",
                message.eventId(), message.cardId(), message.version(), message.occurredAt());
    }
}
