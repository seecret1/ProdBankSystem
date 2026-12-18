package com.github.seecret1.delivery_service.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CustomMetric {

    private final Counter saveDeliveryCounter;

    private final Counter retryProcessingMessageCounter;

    private final Counter dltProcessingMessageCounter;

    public CustomMetric(MeterRegistry meterRegistry) {
        this.saveDeliveryCounter = Counter.builder("bank.delivery-service.save.delivery.counter")
                .description("Counter for save delivery operations")
                .tags("save", "delivery")
                .register(meterRegistry);
        this.retryProcessingMessageCounter = Counter.builder("bank.delivery-service.kafka.retry.processing.message.counter")
                .description("Counter for retry processing messages")
                .register(meterRegistry);
        this.dltProcessingMessageCounter = Counter.builder("bank.delivery-service.kafka.dlt.processing.message.counter")
                .description("Counter for DLT processing messages")
                .register(meterRegistry);
    }

    public void incrementSaveDeliveryCounter() {
        saveDeliveryCounter.increment();
    }

    public void incrementRetryProcessingMessageCounter() {
        retryProcessingMessageCounter.increment();
    }

    public void incrementDltProcessingMessageCounter() {
        dltProcessingMessageCounter.increment();
    }
}
