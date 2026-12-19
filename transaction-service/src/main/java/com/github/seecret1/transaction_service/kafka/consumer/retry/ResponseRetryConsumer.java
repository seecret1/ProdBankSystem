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
public class ResponseRetryConsumer {

    private final CustomMetric customMetric;

    private final TransactionMessageProcessing transactionMessageProcessing;

    @KafkaListener(
            topics = "${app.kafka.response-retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "responseRetryKafkaListenerContainerFactory"
    )
    public void listen(List<ConsumerRecord<String, TransactionMessage>> records) {
        log.info("Retrying transaction response batch: size={}", records.size());
        transactionMessageProcessing.processingResponse(records);
        customMetric.incrementRetryProcessingMessageCounter();
    }
}
