package com.github.seecret1.invoice_service.kafka.consumer.retry;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.metric.CustomMetric;
import com.github.seecret1.invoice_service.service.InvoiceCardActionService;
import com.github.seecret1.invoice_service.service.process.InvoiceProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderRequestsRetryConsumer {

    @Value("${app.kafka.card-action-check-results:card-action-check-results}")
    private String cardActionCheckResults;

    private final CustomMetric customMetric;

    private final InvoiceProcessing invoiceProcessing;

    private final InvoiceCardActionService cardActions;

    private final OrderMessageKafkaProducerService messages;

    @KafkaListener(
            topics = "${app.kafka.request-retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "orderRequestRetryKafkaListenerContainerFactory"
    )
    public void listen(ConsumerRecord<String, OrderInvoiceDto> record) {
        OrderInvoiceDto dto = record.value();
        if (dto.getAction() != null) {
            messages.sendWithWait(cardActionCheckResults, cardActions.check(dto));
            return;
        }
        log.info("Order received: traceId={}, userId={}, productId={}, orderId={}, orderType={}, cardType={}",
                dto.getTraceId(), dto.getUserId(), dto.getProductId(), dto.getOrderId(),
                dto.getOrderType(), dto.getProductType());
        log.info("Key: {}; Partition: {}; Topic: {}; Timestamp: {}",
                record.key(), record.partition(), record.topic(), Instant.ofEpochMilli(record.timestamp()));

        try {
            invoiceProcessing.processOrder(dto);
            log.debug("[topic: {}][traceId: {}]Processing card order successfully", record.topic(), dto.getTraceId());
            customMetric.incrementRetryProcessingMessageCounter();
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
