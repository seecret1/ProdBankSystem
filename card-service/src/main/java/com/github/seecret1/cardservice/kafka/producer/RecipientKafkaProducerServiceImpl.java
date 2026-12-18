package com.github.seecret1.cardservice.kafka.producer;

import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class RecipientKafkaProducerServiceImpl implements RecipientKafkaProducerService {

    private final KafkaProducerDecorator kafkaProducerDecorator;

    private final KafkaTemplate<String, RecipientCardEvent> kafkaTemplate;

    public RecipientKafkaProducerServiceImpl(
            KafkaProducerDecorator kafkaProducerDecorator,
            KafkaTemplate<String, RecipientCardEvent> kafkaTemplate
    ) {
        this.kafkaProducerDecorator = kafkaProducerDecorator;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public CompletableFuture<SendResult<String, RecipientCardEvent>> send(
            String topic, String key, RecipientCardEvent event
    ) {
        var record = new ProducerRecord<>(topic, key, event);
        return kafkaProducerDecorator.send(kafkaTemplate, record);
    }

    private static void loggingMessage(RecipientCardEvent message) {
        log.debug("Order message: eventId={}, cardId={}, version={}, occurredAt={}",
                message.eventId(), message.cardId(), message.version(), message.occurredAt());
    }
}
