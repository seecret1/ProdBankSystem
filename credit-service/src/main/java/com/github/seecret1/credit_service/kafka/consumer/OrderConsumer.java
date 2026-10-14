package com.github.seecret1.credit_service.kafka.consumer;

import com.github.seecret1.credit_service.dto.order.BaseMessage;
import com.github.seecret1.credit_service.service.processing.CreditProcessingService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderConsumer {

    private final CreditProcessingService creditProcessingService;

    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "creditKafkaListenerContainerFactory"
    )
    public void consume(BaseMessage message) {
        creditProcessingService.processOrderResponse(message);
    }
}
