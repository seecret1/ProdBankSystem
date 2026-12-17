package com.github.seecret1.cardservice.kafka.consumer;

import com.github.seecret1.cardservice.metric.CustomMetric;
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
public class DltConsumer {

    private final CustomMetric customMetric;

    @KafkaListener(
            topics = "${app.kafka.dlt-topic}",
            groupId = "${app.kafka.dlt-group-id}",
            containerFactory = "dltCardsKafkaListenerContainerFactory"
    )
    public void listenDlt(
            ConsumerRecord<String, Object> message,
            @Header(value = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String exception
    ) {
        customMetric.incrementDltProcessingMessageCounter();
        log.error("Message in DLT - Order: {}; Original Topic: {}; Offset: {}", message.value(), message.topic(), message.offset());
        log.error("Original exception: {}", exception);
    }
}
