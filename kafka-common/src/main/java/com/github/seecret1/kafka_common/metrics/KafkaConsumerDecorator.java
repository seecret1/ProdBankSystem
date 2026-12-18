package com.github.seecret1.kafka_common.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Consumer;

@Component
public class KafkaConsumerDecorator {

    private final String serviceName;

    private final MeterRegistry registry;

    private final Counter successProcessingCounter;

    private final Counter errorProcessingCounter;

    public KafkaConsumerDecorator(
            MeterRegistry registry,
            @Value("${spring.application.name}") String serviceName
    ) {
        this.registry = registry;
        this.serviceName = serviceName;
        this.successProcessingCounter = Counter.builder("bank." + serviceName + ".kafka.consumer.processing.success.count-message")
                .description("Total count of success messages processed by Kafka consumer")
                .register(registry);
        this.errorProcessingCounter = Counter.builder("bank." + serviceName + ".kafka.consumer.processing.error.count-message")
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
                    "bank." + serviceName + ".kafka.consumer.processing.latency",
                    "topic", record.topic(),
                    "outcome", outcome,
                    "service", serviceName
            ));
        }
        successProcessingCounter.increment();
    }

    public <K, V> void processBatch(
            List<ConsumerRecord<K, V>> records,
            Consumer<List<ConsumerRecord<K, V>>> handler
    ) {
        Timer.Sample sample = Timer.start(registry);
        String outcome = "error";

        try {
            handler.accept(records);
            outcome = "success";
        } catch (Exception e) {
            errorProcessingCounter.increment();
            throw e;
        } finally {
            sample.stop(registry.timer(
                    "bank." + serviceName + ".kafka.consumer.processing.latency",
                    "topic", records.get(0).topic(),
                    "outcome", outcome,
                    "service", serviceName
            ));
        }
        successProcessingCounter.increment();
    }
}
