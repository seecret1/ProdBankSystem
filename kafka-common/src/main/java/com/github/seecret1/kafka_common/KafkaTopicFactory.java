package com.github.seecret1.kafka_common;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.kafka.config.TopicBuilder;

import java.time.Duration;

public class KafkaTopicFactory {

    private final KafkaCommonProperties properties;

    public KafkaTopicFactory(KafkaCommonProperties properties) {
        this.properties = properties;
    }

    public NewTopic regular(String name, int partitions, int replicas) {
        return create(name, partitions, replicas, KafkaTopicType.REGULAR);
    }

    public NewTopic retry(String name, int partitions, int replicas) {
        return create(name, partitions, replicas, KafkaTopicType.RETRY);
    }

    public NewTopic dlt(String name, int partitions, int replicas) {
        return create(name, partitions, replicas, KafkaTopicType.DLT);
    }

    public NewTopic create(
            String name,
            int partitions,
            int replicas,
            KafkaTopicType type
    ) {
        validate(name, partitions, replicas, type);
        Duration retention = properties.getRetention().get(type);

        if (retention == null || retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException("Kafka retention must be positive for topic type " + type);
        }

        return TopicBuilder.name(name)
                .partitions(partitions)
                .replicas(replicas)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, Long.toString(retention.toMillis()))
                .build();
    }

    private void validate(
            String name,
            int partitions,
            int replicas,
            KafkaTopicType type
    ) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Kafka topic name must be set");
        }
        if (partitions <= 0) {
            throw new IllegalArgumentException("Kafka topic partitions must be positive");
        }
        if (replicas <= 0) {
            throw new IllegalArgumentException("Kafka topic replicas must be positive");
        }
        if (type == null) {
            throw new IllegalArgumentException("Kafka topic type must be set");
        }
    }
}
