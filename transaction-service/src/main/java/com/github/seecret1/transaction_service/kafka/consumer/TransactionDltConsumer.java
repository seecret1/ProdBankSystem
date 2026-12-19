package com.github.seecret1.transaction_service.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.transaction_service.metric.CustomMetric;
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
public class TransactionDltConsumer {

    private final CustomMetric customMetric;

    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${app.kafka.dlt-topic}",
            groupId = "${app.kafka.dlt-group-id}",
            containerFactory = "dltKafkaListenerContainerFactory"
    )
    public void listen(
            ConsumerRecord<String, Object> record,
            @Header(value = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String exception
    ) {
        Object message = objectMapper.convertValue(record.value(), Object.class);
        log.error("Message in DLT - Message: {}; Original Topic: {}; Offset: {}", message, record.topic(), record.offset());
        log.error("Original exception: {}", exception);
        customMetric.incrementDltProcessingMessageCounter();
    }
}
