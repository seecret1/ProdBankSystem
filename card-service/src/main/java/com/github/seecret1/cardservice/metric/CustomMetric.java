package com.github.seecret1.cardservice.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CustomMetric {

    private final Counter saveCardCounter;

    private final Counter retryProcessingMessageCounter;

    private final Counter dltProcessingMessageCounter;

    public CustomMetric(MeterRegistry meterRegistry) {
        this.saveCardCounter = Counter.builder("bank.card-service.save.card.counter")
                .description("Counter for save card operations")
                .tags("save", "card")
                .register(meterRegistry);
        this.retryProcessingMessageCounter = Counter.builder("bank.card-service.kafka.retry.processing.message.counter")
                .description("Counter for retry processing messages")
                .register(meterRegistry);
        this.dltProcessingMessageCounter = Counter.builder("bank.card-service.kafka.dlt.processing.message.counter")
                .description("Counter for DLT processing messages")
                .register(meterRegistry);
    }

    public void incrementSaveCardCounter() {
        saveCardCounter.increment();
    }

    public void incrementRetryProcessingMessageCounter() {
        retryProcessingMessageCounter.increment();
    }

    public void incrementDltProcessingMessageCounter() {
        dltProcessingMessageCounter.increment();
    }
}
