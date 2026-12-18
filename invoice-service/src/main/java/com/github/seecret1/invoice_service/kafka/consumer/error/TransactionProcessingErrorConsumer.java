package com.github.seecret1.invoice_service.kafka.consumer.error;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.metric.CustomMetric;
import com.github.seecret1.invoice_service.service.process.impl.error.TransactionErrorProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionProcessingErrorConsumer {

    private final CustomMetric customMetric;

    private final TransactionErrorProcessing errorProcessing;

    @KafkaListener(
            topics = "${app.kafka.transaction-error-topic}",
            groupId = "${app.kafka.error-group-id}",
            containerFactory = "transactionErrorKafkaListenerContainerFactory"
    )
    public void apply(
            ConsumerRecord<String, TransactionMessage> record,
            @Header(value = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String exception
    ) {
        log.error("Transaction message reached error topic: traceId={}, offset={}",
                record.value().getTraceId(), record.offset());
        errorProcessing.process(record.value());
        customMetric.incrementDltProcessingMessageCounter();
    }
}
