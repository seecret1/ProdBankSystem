package com.github.seecet1.outbox_service.producer.impl;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.TransactionOutboxKafkaProducerService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class TransactionOutboxKafkaProducerServiceImpl implements TransactionOutboxKafkaProducerService {

    private final ManualMapper manualMapper;

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    @Override
    public List<KafkaSendResult> sendBatch(List<TransactionOutbox> events) {
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());
        for (TransactionOutbox event : events) {
            try {
                String topic = event.getMessageType() == OutboxMessageType.TRANSACTION_REQUEST
                        ? kafkaProperties.getInvoiceTopic()
                        : kafkaProperties.getPaymentTopic();
                TransactionMessage message = manualMapper.toTransactionMessage(event);
                ProducerRecord<String, TransactionMessage> record = new ProducerRecord<>(topic, event.getTransactionId(), message);
                futures.add(
                        kafkaTemplate.send(record)
                                .handle((result, exception) ->
                                        new KafkaSendResult(event.getId(), exception == null, exception)
                                )
                );
            } catch (RuntimeException exception) {
                futures.add(CompletableFuture.completedFuture(new KafkaSendResult(event.getId(), false, exception)));
            }
        }
        return futures.stream().map(CompletableFuture::join).toList();
    }
}
