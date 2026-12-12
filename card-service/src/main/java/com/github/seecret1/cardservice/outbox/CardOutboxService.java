package com.github.seecret1.cardservice.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardOutboxService {

    private final ObjectMapper objectMapper;

    private final CardJdbcOutboxRepository repository;

    private final KafkaTemplate<String, RecipientCardEvent> kafkaTemplate;

    @Value("${app.outbox.batch-size:100}")
    private int batchSize;

    @Value("${app.outbox.lease-duration:5m}")
    private Duration leaseDuration;

    public void publishPending() {
        Instant claimedAt = Instant.now();
        List<CardOutboxEvent> events = repository.claimBatch(
                batchSize,
                claimedAt,
                claimedAt.minus(leaseDuration)
        );
        if (events.isEmpty()) {
            return;
        }

        List<CompletableFuture<DeliveryResult>> futures = events.stream()
                .map(this::send)
                .toList();
        List<DeliveryResult> results = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        repository.markDelivered(
                results.stream()
                        .filter(DeliveryResult::successful)
                        .map(DeliveryResult::id)
                        .toList(),
                Instant.now()
        );
        List<CardOutboxFailure> failures = results.stream()
                .filter(result -> !result.successful())
                .map(result -> new CardOutboxFailure(result.id(), errorMessage(result.error())))
                .toList();
        repository.releaseFailed(failures);
        if (!failures.isEmpty()) {
            log.warn("Could not publish {} card outbox event(s); they were released for retry", failures.size());
        }
    }

    private CompletableFuture<DeliveryResult> send(CardOutboxEvent event) {
        try {
            RecipientCardEvent payload = objectMapper.readValue(event.payload(), RecipientCardEvent.class);
            var record = new ProducerRecord<>(event.topic(), event.aggregateKey(), payload);
            return kafkaTemplate.send(record)
                    .handle((result, exception) -> new DeliveryResult(event.id(), exception));
        } catch (Exception exception) {
            return CompletableFuture.completedFuture(new DeliveryResult(event.id(), exception));
        }
    }

    private String errorMessage(Throwable error) {
        return error == null || error.getMessage() == null ? "Unknown Kafka error" : error.getMessage();
    }

    private record DeliveryResult(String id, Throwable error) {
        boolean successful() {
            return error == null;
        }
    }
}
