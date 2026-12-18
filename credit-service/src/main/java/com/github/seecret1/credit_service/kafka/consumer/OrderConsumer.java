package com.github.seecret1.credit_service.kafka.consumer;

import com.github.seecret1.credit_service.dto.order.BaseMessage;
import com.github.seecret1.credit_service.service.processing.CreditProcessingService;
import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderConsumer {

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    private final CreditProcessingService creditProcessingService;

    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "creditKafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, BaseMessage> message) {
        kafkaConsumerDecorator.process(message, creditProcessingService::processOrderResponse);
    }
}
