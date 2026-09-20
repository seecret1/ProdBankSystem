package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.service.processed.OrderProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreditConsumer {

    private final OrderProcessing<OrderCreditDto> orderProcessing;

    @KafkaListener(
            topics = "${app.kafka.credit-topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "orderCardKafkaListenerContainerFactory" //TODO: создать отдельный топик
    )
    public void listenOrderCard(
            ConsumerRecord<String, OrderCreditDto> order
    ) {
        OrderCreditDto dto = order.value();
        log.info("Order received: traceId={}, userId={}, creditId={}, createdAt={}",
                dto.getTraceId(), dto.getUserId(), dto.getCreditId(), dto.getCreatedAt());
        log.info("Key: {}; Partition: {}; Topic: {}; Timestamp: {}",
                order.key(), order.partition(), order.topic(), Instant.ofEpochMilli(order.timestamp()));

        try {
            orderProcessing.processOrder(dto);
            log.debug("[topic: {}][traceId: {}]Processing card order successfully", order.topic(), dto.getTraceId());
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
