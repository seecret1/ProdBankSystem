package com.github.seecet1.outbox_service.producer.impl;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.TransactionOutboxKafkaProducerService;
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
public class TransactionOutboxKafkaProducerServiceImpl implements TransactionOutboxKafkaProducerService {

    private final ManualMapper manualMapper;

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    private final KafkaProducerDecorator kafkaProducerDecorator;

    @Override
    public List<KafkaSendResult> sendBatch(List<TransactionOutbox> events) {
        log.debug("Sending transaction outbox batch: size={}", events.size());
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());
        for (TransactionOutbox event : events) {
            try {
                String topic = event.getMessageType() == OutboxMessageType.TRANSACTION_REQUEST
                        ? kafkaProperties.getInvoiceTopic()
                        : kafkaProperties.getPaymentTopic();
                TransactionMessage message = manualMapper.toTransactionMessage(event);
                ProducerRecord<String, TransactionMessage> record = new ProducerRecord<>(topic, event.getTransactionId(), message);
                futures.add(
                        kafkaProducerDecorator.send(kafkaTemplate, record).handle((result, exception) -> {
                            if (exception != null) {
                                log.warn("Failed to send transaction outbox event: outboxId={}, transactionId={}, topic={}",
                                        event.getId(), event.getTransactionId(), topic, exception);
                            }
                            return new KafkaSendResult(event.getId(), exception == null, exception);
                        })
                );
            } catch (RuntimeException exception) {
                log.warn("Could not prepare transaction outbox event: outboxId={}, transactionId={}",
                        event.getId(), event.getTransactionId(), exception);
                futures.add(CompletableFuture.completedFuture(new KafkaSendResult(event.getId(), false, exception)));
            }
        }
        List<KafkaSendResult> results = futures.stream().map(CompletableFuture::join).toList();
        long failures = results.stream().filter(result -> !result.success()).count();
        log.debug("Transaction outbox batch sent: size={}, failures={}", events.size(), failures);
        return results;
    }
}
