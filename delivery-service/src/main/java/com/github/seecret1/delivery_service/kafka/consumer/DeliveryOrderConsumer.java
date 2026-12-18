package com.github.seecret1.delivery_service.kafka.consumer;

import com.github.seecret1.delivery_service.dto.order.OrderCardDeliveryDto;
import com.github.seecret1.delivery_service.kafka.producer.DeliveryKafkaProducerService;
import com.github.seecret1.delivery_service.service.DeliveryService;
import com.github.seecret1.delivery_service.service.processed.DeliveryProcessed;
import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeliveryOrderConsumer {

    private final DeliveryProcessed deliveryProcessed;

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    @KafkaListener(
            topics = "${app.kafka.topic}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "deliveryKafkaListenerContainerFactory"
    )
    public void listenDeliveryOrder(
            ConsumerRecord<String, OrderCardDeliveryDto> event
    ) {
        OrderCardDeliveryDto dto = event.value();
        log.info("Order delivery received: traceId={}, orderId={}, userId={}, originAddress={}, destinationAddress={}, createdAt={}",
                dto.getTraceId(), dto.getOrderId(), dto.getUserId(), dto.getOriginAddress(), dto.getDestinationAddress(), dto.getCreatedAt());
        log.debug("Message details: partition={}, offset={}, timestamp={}", 
                event.partition(), event.offset(), event.timestamp());
        try {
            kafkaConsumerDecorator.process(event, deliveryProcessed::process);
            deliveryProcessed.process(dto);
            log.info("Order delivery processed successfully: traceId={}", dto.getTraceId());
        } catch (Exception ex) {
            log.error("Order delivery processing failed: traceId={}, sending to retry topic", dto.getTraceId(), ex);
            throw ex;
        }
    }
}
