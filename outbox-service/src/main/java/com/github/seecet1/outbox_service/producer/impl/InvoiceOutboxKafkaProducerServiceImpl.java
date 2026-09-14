package com.github.seecet1.outbox_service.producer.impl;

import com.github.seecet1.outbox_service.config.kafka.properties.KafkaProperties;
import com.github.seecet1.outbox_service.dto.KafkaSendResult;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.mapper.ManualMapper;
import com.github.seecet1.outbox_service.producer.InvoiceOutboxKafkaProducerService;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
public class InvoiceOutboxKafkaProducerServiceImpl implements InvoiceOutboxKafkaProducerService {

    private final ManualMapper manualMapper;

    private final KafkaProperties kafkaProperties;

    private final KafkaTemplate<String, TransactionMessage> kafkaTemplate;

    @Override
    public List<KafkaSendResult> sendBatch(List<InvoiceOutbox> events) {
        List<CompletableFuture<KafkaSendResult>> futures = new ArrayList<>(events.size());
        for (InvoiceOutbox event : events) {
            try {
                TransactionMessage message = manualMapper.toTransactionMessage(event);
                ProducerRecord<String, TransactionMessage> record = new ProducerRecord<>(
                        kafkaProperties.getResponseTopic(), event.getId(), message
                );
                futures.add(kafkaTemplate.send(record).handle((result, exception) ->
                        new KafkaSendResult(event.getId(), exception == null, exception)));
            } catch (RuntimeException exception) {
                futures.add(CompletableFuture.completedFuture(
                        new KafkaSendResult(event.getId(), false, exception)
                ));
            }
        }
        return futures.stream().map(CompletableFuture::join).toList();
    }
}
