package com.github.seecret1.transaction_service.kafka.consumer.retry;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.metric.CustomMetric;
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
public class RequestsRetryConsumer {

    private final CustomMetric customMetric;

    private final TransactionMessageProcessing transactionMessageProcessing;

    @KafkaListener(
            topics = "${app.kafka.request-retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "requestRetryKafkaListenerContainerFactory"
    )
    public void listen(List<ConsumerRecord<String, TransactionMessage>> records) {
        log.info("Retrying transaction request batch: size={}", records.size());
        transactionMessageProcessing.processingRequest(records);
        customMetric.incrementRetryProcessingMessageCounter();
    }
}
