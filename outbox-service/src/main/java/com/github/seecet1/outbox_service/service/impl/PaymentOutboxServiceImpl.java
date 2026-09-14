package com.github.seecet1.outbox_service.service.impl;

import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.producer.PaymentMessageKafkaProducerService;
import com.github.seecet1.outbox_service.repository.PaymentOutboxRepository;
import com.github.seecet1.outbox_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service("paymentOutboxService")
@RequiredArgsConstructor
public class PaymentOutboxServiceImpl implements OutboxService<PaymentOutbox> {

    @Value("${app.scheduler.payment-service.limit}")
    private int limit;

    @Value("${app.scheduler.payment-service.lease-duration}")
    private Duration leaseDuration;

    private final PaymentOutboxRepository paymentOutboxRepository;

    private final PaymentMessageKafkaProducerService paymentMessageKafkaProducerService;

    @Override
    public void getAndSendInKafka() {
        Instant now = Instant.now();
        List<PaymentOutbox> batch = paymentOutboxRepository.claimBatch(
                limit,
                now,
                now.minus(leaseDuration)
        );
        if (batch.isEmpty()) {
            return;
        }
        List<KafkaSendResult> results = paymentMessageKafkaProducerService.sendBatch(batch);
        Instant processedAt = Instant.now();

        for (KafkaSendResult result : results) {
            if (result.success()) {
                paymentOutboxRepository.markProcessed(result.outboxId(), processedAt);
            } else {
                paymentOutboxRepository.releaseForRetry(
                        result.outboxId(),
                        result.error() == null ? "Unknown Kafka error" : result.error().getMessage()
                );
            }
        }
    }
}
