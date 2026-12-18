package com.github.seecret1.invoice_service.kafka.consumer.error;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.metric.CustomMetric;
import com.github.seecret1.invoice_service.service.process.impl.error.InvoiceActionErrorProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceActionErrorConsumer {

    private final CustomMetric customMetric;

    private final InvoiceActionErrorProcessing errorProcessing;

    @KafkaListener(
            topics = "${app.kafka.invoice-actions-error-topic}",
            groupId = "${app.kafka.error-group-id}",
            containerFactory = "orderErrorKafkaListenerContainerFactory"
    )
    public void consume(
            ConsumerRecord<String, OrderInvoiceDto> record,
            @Header(value = KafkaHeaders.DLT_EXCEPTION_MESSAGE, required = false) String exception
    ) {
        log.error("Invoice action message reached error topic: traceId={}, offset={}",
                record.value().getTraceId(), record.offset());
        errorProcessing.process(record.value(), exception);
        customMetric.incrementDltProcessingMessageCounter();
    }
}
