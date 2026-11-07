package com.github.seecret1.invoice_service.service.process;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.entity.enums.OrderStatus;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.mapper.InvoiceMapper;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class AbstractOrderErrorProcessing {

    private final OrderMessageKafkaProducerService producerService;

    private final InvoiceMapper invoiceMapper;

    public final void process(OrderInvoiceDto message, String errorMessage) {
        String responseTopic = responseTopic();
        String failureMessage = "Invoice processing failed after retries: " + errorMessage;

        producerService.sendWithWait(
                responseTopic,
                invoiceMapper.toResponse(message, OrderStatus.ERROR, failureMessage, null)
        );
        log.error("Invoice operation exhausted retries: traceId={}, responseTopic={}, error={}",
                message.getTraceId(), responseTopic, errorMessage);
    }

    protected abstract String responseTopic();
}
