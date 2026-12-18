package com.github.seecret1.order_service.kafka.consumer;

import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.metric.CustomMetric;
import com.github.seecret1.order_service.service.OrderCardProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RetryCreditConsumer {

    private final CustomMetric customMetric;

    private final OrderCardProcessingService<OrderCreditDto> orderCardProcessingService;

    @KafkaListener(
            topics = "${app.kafka.retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "retryCreditOrderKafkaListenerContainerFactory"
    )
    public void listenRetry(
            ConsumerRecord<String, OrderCreditDto> event,
            @Header(value = "retry-count", required = false) Integer retryCount
    ) {
        int currentRetry = retryCount != null ? retryCount : 1;
        log.info("Retry delivery received traceId={}, retryCount={}, originalTopic={}",
                event.value().getTraceId(), currentRetry, event.topic());
        try {
            orderCardProcessingService.createOrder(event.value());
            log.info("Retry processed successfully traceId={}", event.value().getTraceId());
            customMetric.incrementRetryProcessingMessageCounter();
        } catch (Exception ex) {
            log.error("Retry processing failed for traceId={}", event.value().getTraceId(), ex);
            throw ex;
        }
    }
}
