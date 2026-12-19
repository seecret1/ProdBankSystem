package com.github.seecet1.outbox_service.producer.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.RecipientOutbox;
import com.github.seecet1.outbox_service.producer.RecipientOutboxKafkaProducerService;
import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class RecipientOutboxKafkaProducerServiceImpl
        implements RecipientOutboxKafkaProducerService {

    private final ObjectMapper objectMapper;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    public RecipientOutboxKafkaProducerServiceImpl(
            ObjectMapper objectMapper,
            @Qualifier("orderDltKafkaTemplate") KafkaTemplate<String, Object> kafkaTemplate,
            KafkaProducerDecorator kafkaProducerDecorator) {
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaProducerDecorator = kafkaProducerDecorator;
    }

    @Override
    public List<KafkaSendResult> sendBatch(List<RecipientOutbox> events) {
        log.debug("Sending recipient outbox batch: size={}", events.size());
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());
        for (RecipientOutbox event : events) {
            try {
                var payload = objectMapper.readTree(event.getPayload());
                var record = new ProducerRecord<String, Object>(
                        event.getTopic(), event.getAggregateKey(), payload
                );
                futures.add(kafkaProducerDecorator.send(kafkaTemplate, record).handle((result, exception) -> {
                    if (exception != null) {
                        log.warn("Failed to send recipient outbox event: outboxId={}, topic={}",
                                event.getId(), event.getTopic(), exception);
                    }
                    return new KafkaSendResult(event.getId(), exception == null, exception);
                }));
            } catch (Exception exception) {
                log.warn("Could not prepare recipient outbox event: outboxId={}, topic={}",
                        event.getId(), event.getTopic(), exception);
                futures.add(CompletableFuture.completedFuture(
                        new KafkaSendResult(event.getId(), false, exception)
                ));
            }
        }
        List<KafkaSendResult> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();
        long failures = results.stream().filter(result -> !result.success()).count();
        log.debug("Recipient outbox batch sent: size={}, failures={}", events.size(), failures);
        return results;
    }
}
