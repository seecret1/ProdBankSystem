package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.service.impl.DeliveryResultService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryResultConsumer {
    private final DeliveryResultService service;

    @KafkaListener(
            topics = "${app.kafka.delivery-result-topic:delivery-results}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "deliveryResultKafkaListenerContainerFactory"
    )
    public void receive(BaseMessage message) {
        service.process(message);
    }
}
