package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.producer.TransactionOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.TransactionOutboxRepository;
import com.github.seecet1.outbox_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service("transactionOutboxService")
@RequiredArgsConstructor
public class TransactionOutboxServiceImpl implements OutboxService<TransactionOutbox> {

    @Value("${app.scheduler.transaction-service.limit}")
    private int limit;

    @Value("${app.scheduler.transaction-service.lease-duration}")
    private Duration leaseDuration;

    private final TransactionOutboxRepository transactionOutboxRepository;
    private final TransactionOutboxKafkaProducerService kafkaProducerService;

    @Override
    public void getAndSendInKafka() {
        Instant claimedAt = Instant.now();
        List<TransactionOutbox> batch = transactionOutboxRepository.claimBatch(
                limit,
                claimedAt,
                claimedAt.minus(leaseDuration)
        );
        if (batch.isEmpty()) {
            return;
        }

        Map<String, TransactionOutbox> eventsById = batch.stream()
                .collect(Collectors.toMap(TransactionOutbox::getId, Function.identity()));
        List<KafkaSendResult> results = kafkaProducerService.sendBatch(batch);
        Instant processedAt = Instant.now();

        for (KafkaSendResult result : results) {
            if (result.success()) {
                transactionOutboxRepository.markProcessed(eventsById.get(result.outboxId()), processedAt);
            } else {
                transactionOutboxRepository.releaseForRetry(
                        result.outboxId(),
                        result.error() == null ? "Unknown Kafka error" : result.error().getMessage()
                );
            }
        }
    }
}
