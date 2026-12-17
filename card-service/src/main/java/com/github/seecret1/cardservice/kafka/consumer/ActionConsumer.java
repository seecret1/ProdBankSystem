package com.github.seecret1.cardservice.kafka.consumer;

import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.metric.kafka.KafkaConsumerDecorator;
import com.github.seecret1.cardservice.service.processing.CardActionProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ActionConsumer {

    private final CardActionProcessing cardActionProcessing;

    private final KafkaConsumerDecorator kafkaConsumerDecorator;

    @KafkaListener(
            topics = "${app.kafka.card-action-results:card-action-results}",
            groupId = "${app.kafka.group-id}",
            containerFactory = "cardActionKafkaListenerContainerFactory"
    )
    public void listenOrderCardResponses(
            ConsumerRecord<String, OrderUpdateCardDto> order
    ) {
        OrderUpdateCardDto message = order.value();
        log.info("Response order received: traceId={} action={}, userId={}, cardId={}, cardType={}",
                message.getTraceId(), message.getAction(), message.getUserId(), message.getCardId(), message.getCardType());
        log.info("Key: {}; Partition: {}; Topic: {}; Timestamp: {}",
                order.key(), order.partition(), order.topic(), Instant.ofEpochMilli(order.timestamp()));

        try {
            kafkaConsumerDecorator.process(order, cardActionProcessing::complete);
            log.debug("Received response order body: {}", message);
        } catch (Exception e) {
            log.error("Error processing order: traceId={}, cardId={}, error={}",
                    message.getTraceId(), message.getCardId(), e.getMessage(), e);
            throw e;
        }
    }
}
