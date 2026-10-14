package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderUpdateCardConsumer {

    private final OrderProcessing<OrderUpdateCardDto> service;

    @KafkaListener(
            topics = "${app.kafka.orders-update-card}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "orderUpdateCardKafkaListenerContainerFactory"
    )
    public void listenOrderCard(OrderUpdateCardDto request) {
        service.processOrder(request);
    }
}
