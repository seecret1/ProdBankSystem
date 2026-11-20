package com.github.seecret1.kafka_common;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.TopicConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.util.HashMap;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaCommonAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaCommonAutoConfiguration.class));

    @Test
    void createsTopicsWithRetentionByType() {
        contextRunner
                .withPropertyValues(
                        "bank.kafka.retention.regular=2d",
                        "bank.kafka.retention.retry=5d",
                        "bank.kafka.retention.dlt=20d"
                )
                .run(context -> {
                    KafkaTopicFactory factory = context.getBean(KafkaTopicFactory.class);

                    var regular = factory.regular("events", 3, 2);
                    var retry = factory.retry("events-retry", 3, 2);
                    var dlt = factory.dlt("events-dlt", 3, 2);

                    assertThat(regular.configs())
                            .containsEntry(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                            .containsEntry(TopicConfig.RETENTION_MS_CONFIG, "172800000");
                    assertThat(retry.configs())
                            .containsEntry(TopicConfig.RETENTION_MS_CONFIG, "432000000");
                    assertThat(dlt.configs())
                            .containsEntry(TopicConfig.RETENTION_MS_CONFIG, "1728000000");
                });
    }

    @Test
    void appliesProducerBatchSettings() {
        contextRunner
                .withPropertyValues(
                        "bank.kafka.producer.compression-type=lz4",
                        "bank.kafka.producer.batch-size=256KB",
                        "bank.kafka.producer.linger=25ms"
                )
                .run(context -> {
                    var config = new HashMap<String, Object>();
                    context.getBean(KafkaProducerSettings.class).applyTo(config);

                    assertThat(config)
                            .containsEntry(ProducerConfig.COMPRESSION_TYPE_CONFIG, "lz4")
                            .containsEntry(ProducerConfig.BATCH_SIZE_CONFIG, 262144)
                            .containsEntry(ProducerConfig.LINGER_MS_CONFIG, 25);
                });
    }

    @Test
    void preservesExplicitServiceProducerOverrides() {
        contextRunner.run(context -> {
            var config = new HashMap<String, Object>();
            config.put(ProducerConfig.BATCH_SIZE_CONFIG, 1024);

            context.getBean(KafkaProducerSettings.class).applyTo(config);

            assertThat(config)
                    .containsEntry(ProducerConfig.BATCH_SIZE_CONFIG, 1024)
                    .containsEntry(ProducerConfig.COMPRESSION_TYPE_CONFIG, "zstd")
                    .containsEntry(ProducerConfig.LINGER_MS_CONFIG, 10);
        });
    }

    @Test
    void providesCustomizerForSpringBootManagedProducerFactory() {
        contextRunner.run(context -> assertThat(context)
                .hasSingleBean(DefaultKafkaProducerFactoryCustomizer.class));
    }
}
