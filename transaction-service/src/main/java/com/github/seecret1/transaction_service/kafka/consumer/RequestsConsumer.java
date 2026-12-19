package com.github.seecret1.transaction_service.kafka.consumer;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.service.process.TransactionMessageProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RequestsConsumer {

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    private final TransactionMessageProcessing transactionMessageProcessing;

    @KafkaListener(
            topics = "${app.kafka.request-topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "requestKafkaListenerContainerFactory"
    )
    public void listen(List<ConsumerRecord<String, TransactionMessage>> records) {
        log.info("Payment received batch size: {}", records.size());

        try {
            kafkaConsumerDecorator.processBatch(records, batch -> {
                records.stream()
                        .map(ConsumerRecord::value)
                        .toList();
            });
            transactionMessageProcessing.processingRequest(records);
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
