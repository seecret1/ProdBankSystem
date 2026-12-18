package com.github.seecret1.invoice_service.kafka.consumer.retry;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.metric.CustomMetric;
import com.github.seecret1.invoice_service.service.process.TransactionProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionRetryConsumer {

    private final CustomMetric customMetric;

    private final TransactionProcessing transactionProcessing;

    @KafkaListener(
            topics = "${app.kafka.invoice-transaction-retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "transactionRetryKafkaListenerContainerFactory"
    )
    public void listen(List<ConsumerRecord<String, TransactionMessage>> records) {
        List<TransactionMessage> messages = records.stream()
                .map(ConsumerRecord::value)
                .toList();
        log.info("Invoice transaction batch received: size={}", messages.size());

        try {
            transactionProcessing.transactionProcessing(messages);
            log.debug("Invoice transaction batch processed: size={}", messages.size());
            customMetric.incrementRetryProcessingMessageCounter();
        } catch (Exception ex) {
            log.error("Error processing transaction. Send to retry topic", ex);
            throw ex;
        }
    }
}
