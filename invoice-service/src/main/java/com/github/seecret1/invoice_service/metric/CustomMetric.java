package com.github.seecret1.invoice_service.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CustomMetric {

    private final Counter saveInvoiceCounter;

    private final Counter retryProcessingMessageCounter;

    private final Counter dltProcessingMessageCounter;

    public CustomMetric(MeterRegistry meterRegistry) {
        this.saveInvoiceCounter = Counter.builder("bank.invoice-service.save.card.counter")
                .description("Counter for invoice card operations")
                .tags("save", "invoice")
                .register(meterRegistry);
        this.retryProcessingMessageCounter = Counter.builder("bank.card-service.kafka.retry.processing.message.counter")
                .description("Counter for retry processing messages")
                .register(meterRegistry);
        this.dltProcessingMessageCounter = Counter.builder("bank.card-service.kafka.dlt.processing.message.counter")
                .description("Counter for DLT processing messages")
                .register(meterRegistry);
    }

    public void incrementSaveInvoiceCounter() {
        saveInvoiceCounter.increment();
    }

    public void incrementRetryProcessingMessageCounter() {
        retryProcessingMessageCounter.increment();
    }

    public void incrementDltProcessingMessageCounter() {
        dltProcessingMessageCounter.increment();
    }
}
