package com.github.seecret1.order_service.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CustomMetric {

    private final Counter saveOrderCounter;

    private final Counter retryProcessingMessageCounter;

    private final Counter dltProcessingMessageCounter;

    public CustomMetric(MeterRegistry meterRegistry) {
        this.saveOrderCounter = Counter.builder("bank.order-service.save.order.counter")
                .description("Counter for save order operations")
                .tags("save", "order")
                .register(meterRegistry);
        this.retryProcessingMessageCounter = Counter.builder("bank.order-service.kafka.retry.processing.message.counter")
                .description("Counter for retry processing messages")
                .register(meterRegistry);
        this.dltProcessingMessageCounter = Counter.builder("bank.order-service.kafka.dlt.processing.message.counter")
                .description("Counter for DLT processing messages")
                .register(meterRegistry);
    }

    public void incrementSaveOrderCounter() {
        saveOrderCounter.increment();
    }

    public void incrementRetryProcessingMessageCounter() {
        retryProcessingMessageCounter.increment();
    }

    public void incrementDltProcessingMessageCounter() {
        dltProcessingMessageCounter.increment();
    }
}
