package com.github.seecret1.kafka_common;

import com.github.seecret1.kafka_common.metrics.KafkaConsumerDecorator;
import com.github.seecret1.kafka_common.metrics.KafkaProducerDecorator;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.HashMap;

@AutoConfiguration
@ConditionalOnClass({NewTopic.class, ProducerConfig.class})
@EnableConfigurationProperties(KafkaCommonProperties.class)
public class KafkaCommonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public KafkaTopicFactory kafkaTopicFactory(KafkaCommonProperties properties) {
        return new KafkaTopicFactory(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public KafkaProducerSettings kafkaProducerSettings(KafkaCommonProperties properties) {
        return new KafkaProducerSettings(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public KafkaProducerDecorator kafkaProducerDecorator(
            MeterRegistry registry,
            @Value("${spring.application.name}") String serviceName
    ) {
        return new KafkaProducerDecorator(registry, serviceName);
    }

    @Bean
    @ConditionalOnMissingBean
    public KafkaConsumerDecorator kafkaConsumerDecorator(
            MeterRegistry registry,
            @Value("${spring.application.name}") String serviceName
    ) {
        return new KafkaConsumerDecorator(registry, serviceName);
    }

    @Bean
    public DefaultKafkaProducerFactoryCustomizer kafkaCommonProducerFactoryCustomizer(
            KafkaProducerSettings settings
    ) {
        return producerFactory -> {
            var config = new HashMap<String, Object>(producerFactory.getConfigurationProperties());
            settings.applyTo(config);
            producerFactory.updateConfigs(config);
        };
    }
}
