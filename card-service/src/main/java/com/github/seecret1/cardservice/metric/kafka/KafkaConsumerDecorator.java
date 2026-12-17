package com.github.seecret1.cardservice.metric.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Component
public class KafkaConsumerDecorator {

    private final MeterRegistry registry;

    private final Counter successProcessingCounter;

    private final Counter errorProcessingCounter;

    public KafkaConsumerDecorator(MeterRegistry registry) {
        this.registry = registry;
        this.successProcessingCounter = Counter.builder("bank.card.kafka.consumer.processing.success.count-message")
                .description("Total count of success messages processed by Kafka consumer")
                .register(registry);
        this.errorProcessingCounter = Counter.builder("bank.card.kafka.consumer.processing.error.count-message")
                .description("Total count of error messages processed by Kafka consumer")
                .register(registry);
    }

    public <K, V> void process(
            ConsumerRecord<K, V> record,
            Consumer<? super V> handler
    ) {
        Timer.Sample sample = Timer.start(registry);
        String outcome = "error";

        try {
            handler.accept(record.value());
            outcome = "success";
        } catch (Exception e) {
            errorProcessingCounter.increment();
            throw e;
        } finally {
            sample.stop(registry.timer(
                    "bank.card.kafka.consumer.processing.latency",
                    "topic", record.topic(),
                    "outcome", outcome
            ));
        }
        successProcessingCounter.increment();
    }
}
