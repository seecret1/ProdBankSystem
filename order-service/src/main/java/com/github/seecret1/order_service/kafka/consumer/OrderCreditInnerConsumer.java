package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.service.OrderCardProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreditInnerConsumer {

    private final OrderCardProcessingService<OrderCreditDto> creditService;

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    @KafkaListener(
            topics = "${app.kafka.inner-credit-topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "orderCreditKafkaListenerContainerFactory"
    )
    public void createCredit(ConsumerRecord<String, OrderCreditDto> record) {
        OrderCreditDto message = record.value();
        log.info("Order received: traceId={}, userId={}, creditId={}, createdAt={}",
                message.getTraceId(), message.getUserId(), message.getCreditId(), message.getCreatedAt());
        log.info("Key: {}; Partition: {}; Topic: {}; Timestamp: {}",
                record.key(), record.partition(), record.topic(), Instant.ofEpochMilli(record.timestamp()));

        try {
            kafkaConsumerDecorator.process(record, creditService::createOrder);
            log.debug("[topic: {}][traceId: {}]Processing card order successfully", record.topic(), message.getTraceId());
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
