package com.github.seecet1.outbox_service.producer.impl;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.InvoiceOutboxKafkaProducerService;
import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
@RequiredArgsConstructor
public class InvoiceOutboxKafkaProducerServiceImpl implements InvoiceOutboxKafkaProducerService {

    private final ManualMapper manualMapper;

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    @Override
    public List<KafkaSendResult> sendBatch(List<InvoiceOutbox> events) {
        log.debug("Sending invoice outbox batch: size={}", events.size());
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());
        for (InvoiceOutbox event : events) {
            try {
                TransactionMessage message = manualMapper.toTransactionMessage(event);
                ProducerRecord<String, TransactionMessage> record = new ProducerRecord<>(
                        kafkaProperties.getResponseTopic(), event.getId(), message
                );
                futures.add(kafkaProducerDecorator.send(kafkaTemplate, record).handle((result, exception) -> {
                    if (exception != null) {
                        log.warn("Failed to send invoice outbox event: outboxId={}, topic={}",
                                event.getId(), kafkaProperties.getResponseTopic(), exception);
                    }
                    return new KafkaSendResult(event.getId(), exception == null, exception);
                }));
            } catch (RuntimeException exception) {
                log.warn("Could not prepare invoice outbox event: outboxId={}",
                        event.getId(), exception);
                futures.add(CompletableFuture.completedFuture(
                        new KafkaSendResult(event.getId(), false, exception)
                ));
            }
        }
        List<KafkaSendResult> results = futures.stream().map(CompletableFuture::join).toList();
        long failures = results.stream().filter(result -> !result.success()).count();
        log.debug("Invoice outbox batch sent: size={}, failures={}", events.size(), failures);
        return results;
    }
}
