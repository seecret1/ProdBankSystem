package com.github.seecret1.invoice_service.kafka.consumer.retry;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.service.process.InvoiceProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderInvoiceCreateRetryConsumer {

    private final InvoiceProcessing invoiceProcessingImpl;

    @KafkaListener(
            topics = "${app.kafka.retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "orderCreateInvoiceRetryKafkaListenerContainerFactory"
    )
    public void listen(ConsumerRecord<String, OrderInvoiceDto> record) {
        OrderInvoiceDto dto = record.value();
        log.info("Order received: traceId={}, userId={}, productId={}, productType={}, orderId={}, orderType={}, invoiceType={}",
                dto.getTraceId(), dto.getUserId(), dto.getProductId(), dto.getProductType(),
                dto.getOrderId(), dto.getOrderType(), dto.getInvoiceType());
        log.info("Key: {}; Partition: {}; Topic: {}; Timestamp: {}",
                record.key(), record.partition(), record.topic(), Instant.ofEpochMilli(record.timestamp()));

        try {
            invoiceProcessingImpl.createInvoice(dto);
            log.debug("[topic: {}][traceId: {}]Processing card order successfully", record.topic(), dto.getTraceId());
        } catch (Exception ex) {
            log.error("Error while creating order. Send to retry topic", ex);
            throw ex;
        }
    }
}
