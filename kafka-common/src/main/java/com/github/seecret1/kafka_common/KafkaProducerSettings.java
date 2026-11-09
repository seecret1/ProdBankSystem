package com.github.seecret1.kafka_common;

import org.apache.kafka.clients.producer.ProducerConfig;

import java.time.Duration;
import java.util.Map;

public class KafkaProducerSettings {

    private final KafkaCommonProperties properties;

    public KafkaProducerSettings(KafkaCommonProperties properties) {
        this.properties = properties;
    }

    public void applyTo(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException("Kafka producer config must be set");
        }

        var producer = properties.getProducer();
        String compressionType = producer.getCompressionType();
        if (compressionType == null || compressionType.isBlank()) {
            throw new IllegalArgumentException("Kafka compression type must be set");
        }

        if (producer.getBatchSize() == null) {
            throw new IllegalArgumentException("Kafka batch size must be set");
        }
        long batchSize = producer.getBatchSize().toBytes();
        if (batchSize <= 0 || batchSize > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Kafka batch size is out of range: " + batchSize);
        }

        Duration linger = producer.getLinger();
        if (linger == null || linger.isNegative() || linger.toMillis() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Kafka linger must be between 0 and " + Integer.MAX_VALUE + " ms");
        }

        config.putIfAbsent(ProducerConfig.COMPRESSION_TYPE_CONFIG, compressionType);
        config.putIfAbsent(ProducerConfig.BATCH_SIZE_CONFIG, Math.toIntExact(batchSize));
        config.putIfAbsent(ProducerConfig.LINGER_MS_CONFIG, Math.toIntExact(linger.toMillis()));
    }
}
