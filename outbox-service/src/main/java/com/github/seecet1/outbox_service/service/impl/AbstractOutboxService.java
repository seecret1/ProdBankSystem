package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.OutboxRetry;
import com.github.seecet1.outbox_service.entity.BaseOutboxEntity;
import com.github.seecet1.outbox_service.producer.OutboxKafkaProducer;
import com.github.seecet1.outbox_service.repository.OutboxDeliveryRepository;
import com.github.seecet1.outbox_service.service.OutboxService;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
public abstract class AbstractOutboxService<T extends BaseOutboxEntity> implements OutboxService<T> {

    private final OutboxDeliveryRepository<T> repository;

    private final OutboxKafkaProducer<T> producer;

    private final Duration leaseDuration;

    private final int limit;

    protected AbstractOutboxService(
            OutboxDeliveryRepository<T> repository,
            OutboxKafkaProducer<T> producer,
            int limit,
            Duration leaseDuration
    ) {
        this.repository = repository;
        this.producer = producer;
        this.limit = limit;
        this.leaseDuration = leaseDuration;
    }

    @Override
    public final void getAndSendInKafka() {
        Instant claimedAt = Instant.now();
        List<T> batch = repository.claimBatch(
                limit,
                claimedAt,
                claimedAt.minus(leaseDuration)
        );
        if (batch.isEmpty()) {
            return;
        }
        String serviceName = getClass().getSimpleName();
        log.debug("Outbox batch claimed: service={}, size={}", serviceName, batch.size());

        Map<String, T> eventsById = batch.stream()
                .collect(Collectors.toMap(BaseOutboxEntity::getId, Function.identity()));
        List<KafkaSendResult> results = producer.sendBatch(batch);
        results.forEach(result -> requireEvent(eventsById, result.outboxId()));
        Map<String, KafkaSendResult> resultsById = results.stream()
                .collect(Collectors.toMap(KafkaSendResult::outboxId, Function.identity()));

        List<T> processed = batch.stream()
                .filter(event -> {
                    KafkaSendResult result = resultsById.get(event.getId());
                    return result != null && result.success();
                })
                .toList();
        List<OutboxRetry> retries = batch.stream()
                .filter(event -> {
                    KafkaSendResult result = resultsById.get(event.getId());
                    return result == null || !result.success();
                })
                .map(event -> toRetry(event, resultsById.get(event.getId())))
                .toList();

        repository.markProcessedBatch(processed, Instant.now());
        repository.releaseForRetryBatch(retries);
        if (retries.isEmpty()) {
            log.debug("Outbox batch delivered: service={}, processed={}",
                    serviceName, processed.size());
        } else {
            log.warn("Outbox batch completed with retries: service={}, processed={}, retries={}",
                    serviceName, processed.size(), retries.size());
        }
    }

    private T requireEvent(Map<String, T> eventsById, String outboxId) {
        T event = eventsById.get(outboxId);
        if (event == null) {
            log.error("Kafka producer returned unknown outbox id: outboxId={}", outboxId);
            throw new IllegalStateException(
                    "Kafka producer returned unknown outbox id: " + outboxId
            );
        }
        return event;
    }

    private OutboxRetry toRetry(T event, KafkaSendResult result) {
        if (result == null) {
            return new OutboxRetry(event.getId(), "Kafka producer returned no result");
        }
        return new OutboxRetry(
                event.getId(),
                result.error() == null ? "Unknown Kafka error" : result.error().getMessage()
        );
    }
}
