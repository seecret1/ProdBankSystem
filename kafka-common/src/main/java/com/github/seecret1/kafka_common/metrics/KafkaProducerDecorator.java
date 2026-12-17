package com.github.seecret1.kafka_common.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class KafkaProducerDecorator {

    private final String serviceName;

    private final MeterRegistry registry;

    private final Counter successCounter;

    private final Counter errorCounter;

    private final Map<String, Timer> timers = new ConcurrentHashMap<>();

    public KafkaProducerDecorator(
            MeterRegistry registry,
            @Value("${spring.application.name}") String serviceName
    ) {
        this.registry = registry;
        this.serviceName = serviceName;
        this.successCounter = Counter.builder("bank." + serviceName + ".kafka.producer.sending.success-counter")
                .description("Number of successful messages sent to Kafka")
                .register(registry);
        this.errorCounter = Counter.builder("bank." + serviceName + ".kafka.producer.sending.error-counter")
                .description("Number of failed messages sent to Kafka")
                .register(registry);
    }

    public <K, V> CompletableFuture<SendResult<K, V>> send(
            KafkaTemplate<K, V> kafkaTemplate,
            ProducerRecord<K, V> record
    ) {
        String topic = record.topic();
        Timer timer = timers.computeIfAbsent(topic, name ->
                Timer.builder("bank." + serviceName + ".kafka.producer.sending.latency")
                        .description("Latency of sending messages to Kafka topic")
                        .tags("topic", name, "service", serviceName)
                        .register(registry)
        );
        Timer.Sample sample = Timer.start(registry);

        CompletableFuture<SendResult<K, V>> future;
        try {
            future = kafkaTemplate.send(record);
        } catch (RuntimeException exception) {
            sample.stop(timer);
            errorCounter.increment();
            throw exception;
        }

        future.whenComplete((result, exception) -> {
            sample.stop(timer);
            if (exception == null) {
                successCounter.increment();
            } else {
                errorCounter.increment();
                log.error("Kafka send failed: topic={}", topic, exception);
            }
        });
        return future;
    }
}
