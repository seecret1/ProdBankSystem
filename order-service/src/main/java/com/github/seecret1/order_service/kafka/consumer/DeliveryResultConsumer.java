package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.service.processed.DeliveryResultProcessed;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryResultConsumer {

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    private final DeliveryResultProcessed deliveryResultProcessed;

    @KafkaListener(
            topics = "${app.kafka.delivery-result-topic:delivery-results}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "deliveryResultKafkaListenerContainerFactory"
    )
    public void receive(ConsumerRecord<String, BaseMessage> message) {
        kafkaConsumerDecorator.process(message, deliveryResultProcessed::processDelivery);
    }
}
