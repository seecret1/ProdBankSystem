package com.github.seecret1.invoice_service.kafka.consumer.retry;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.kafka.producer.OrderMessageKafkaProducerService;
import com.github.seecret1.invoice_service.metric.CustomMetric;
import com.github.seecret1.invoice_service.service.InvoiceCardActionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InvoiceCardActionRetryConsumer {

    @Value("${app.kafka.invoice-action-results}")
    private String resultsTopic;

    private final CustomMetric customMetric;

    private final InvoiceCardActionService service;

    private final OrderMessageKafkaProducerService messages;

    @KafkaListener(
            topics = "${app.kafka.invoice-actions-retry-topic}",
            groupId = "${app.kafka.retry-group-id}",
            containerFactory = "invoiceActionRetryKafkaListenerContainerFactory"
    )
    public void apply(OrderInvoiceDto request) {
        var result = service.apply(request);
        messages.sendWithWait(resultsTopic, result);
        customMetric.incrementRetryProcessingMessageCounter();
    }
}
