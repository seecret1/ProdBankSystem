package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.producer.InvoiceOutboxKafkaProducerService;
import com.github.seecet1.outbox_service.repository.InvoiceOutboxRepository;
import com.github.seecet1.outbox_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service("invoiceOutboxService")
@RequiredArgsConstructor
public class InvoiceOutboxServiceImpl implements OutboxService<InvoiceOutbox> {

    @Value("${app.scheduler.invoice-service.limit}")
    private int limit;

    @Value("${app.scheduler.invoice-service.lease-duration}")
    private Duration leaseDuration;

    private final InvoiceOutboxRepository repository;
    private final InvoiceOutboxKafkaProducerService producerService;

    @Override
    public void getAndSendInKafka() {
        Instant claimedAt = Instant.now();
        List<InvoiceOutbox> batch = repository.claimBatch(
                limit, claimedAt, claimedAt.minus(leaseDuration)
        );
        if (batch.isEmpty()) {
            return;
        }

        List<KafkaSendResult> results = producerService.sendBatch(batch);
        Instant processedAt = Instant.now();
        List<String> processedIds = results.stream()
                .filter(KafkaSendResult::success)
                .map(KafkaSendResult::outboxId)
                .toList();
        List<InvoiceOutboxRepository.RetryUpdate> retries = results.stream()
                .filter(result -> !result.success())
                .map(result -> new InvoiceOutboxRepository.RetryUpdate(
                        result.outboxId(),
                        result.error() == null ? "Unknown Kafka error" : result.error().getMessage()
                ))
                .toList();

        repository.markProcessedBatch(processedIds, processedAt);
        repository.releaseForRetryBatch(retries);
    }
}
