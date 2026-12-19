package com.github.seecret1.transaction_service.metric;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class CustomMetric {

    private final Counter saveTransactionCounter;

    private final Counter retryProcessingMessageCounter;

    private final Counter dltProcessingMessageCounter;

    public CustomMetric(MeterRegistry meterRegistry) {
        this.saveTransactionCounter = Counter.builder("bank.transaction-service.save.transaction.counter")
                .description("Counter for save transaction operations")
                .tags("save", "transaction")
                .register(meterRegistry);
        this.retryProcessingMessageCounter = Counter.builder("bank.transaction-service.kafka.retry.processing.message.counter")
                .description("Counter for retry processing messages")
                .register(meterRegistry);
        this.dltProcessingMessageCounter = Counter.builder("bank.v-service.kafka.dlt.processing.message.counter")
                .description("Counter for DLT processing messages")
                .register(meterRegistry);
    }

    public void incrementSaveTransactionCounter() {
        saveTransactionCounter.increment();
    }

    public void incrementRetryProcessingMessageCounter() {
        retryProcessingMessageCounter.increment();
    }

    public void incrementDltProcessingMessageCounter() {
        dltProcessingMessageCounter.increment();
    }
}
