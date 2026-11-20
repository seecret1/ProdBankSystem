package com.github.seecret1.payment_service.config.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.payment_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.payment_service.config.kafka.properties.RetryProperties;
import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.recipient.RecipientInvoiceEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientCardEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientUserEvent;
import com.github.seecret1.kafka_common.KafkaTopicFactory;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@EnableKafka
@Configuration
@RequiredArgsConstructor
public class KafkaConfig {

    private final KafkaProperties kafkaProperties;

    private final RetryProperties retryProperties;

    private final KafkaSslConfig kafkaSslConfig;

    private final ObjectMapper objectMapper;

    private final KafkaTopicFactory kafkaTopicFactory;

    @Bean
    public NewTopic invoiceTopic() {
        return kafkaTopicFactory.regular(kafkaProperties.getTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic retryTopic() {
        return kafkaTopicFactory.retry(kafkaProperties.getRetryTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic innerTopic() {
        return kafkaTopicFactory.regular(kafkaProperties.getInnerTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic orderDltTopic() {
        return kafkaTopicFactory.dlt(kafkaProperties.getDltTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic recipientUsersTopic() {
        return compactedTopic(kafkaProperties.getRecipientUsersTopic());
    }

    @Bean
    public NewTopic recipientInvoicesTopic() {
        return compactedTopic(kafkaProperties.getRecipientInvoicesTopic());
    }

    @Bean
    public NewTopic recipientCardsTopic() {
        return compactedTopic(kafkaProperties.getRecipientCardsTopic());
    }

    @Bean
    public RetryTemplate kafkaRetryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();

        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy();
        retryPolicy.setMaxAttempts(retryProperties.getMaxAttempts());

        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(retryProperties.getDelay());
        backOffPolicy.setMultiplier(retryProperties.getMultiplier());
        backOffPolicy.setMaxInterval(retryProperties.getMaxInterval());

        retryTemplate.setRetryPolicy(retryPolicy);
        retryTemplate.setBackOffPolicy(backOffPolicy);

        return retryTemplate;
    }

    @Bean
    public ConsumerFactory<String, TransactionMessage> consumerBaseMessageFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, TransactionMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, TransactionMessage.class);
    }

    @Bean
    public ConsumerFactory<String, Object> consumerDltFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getDltGroupId());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, Object.class.getName());

        return getDefaultKafkaConsumerFactory(config, Object.class);
    }

    @Bean
    public ConsumerFactory<String, RecipientUserEvent> recipientUserConsumerFactory() {
        return recipientConsumerFactory(RecipientUserEvent.class);
    }

    @Bean
    public ConsumerFactory<String, RecipientInvoiceEvent> recipientInvoiceConsumerFactory() {
        return recipientConsumerFactory(RecipientInvoiceEvent.class);
    }

    @Bean
    public ConsumerFactory<String, RecipientCardEvent> recipientCardConsumerFactory() {
        return recipientConsumerFactory(RecipientCardEvent.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RecipientUserEvent> recipientUserKafkaListenerContainerFactory(
            ConsumerFactory<String, RecipientUserEvent> recipientUserConsumerFactory
    ) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, RecipientUserEvent>();
        factory.setConsumerFactory(recipientUserConsumerFactory);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RecipientInvoiceEvent> recipientInvoiceKafkaListenerContainerFactory(
            ConsumerFactory<String, RecipientInvoiceEvent> recipientInvoiceConsumerFactory
    ) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, RecipientInvoiceEvent>();
        factory.setConsumerFactory(recipientInvoiceConsumerFactory);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, RecipientCardEvent> recipientCardKafkaListenerContainerFactory(
            ConsumerFactory<String, RecipientCardEvent> recipientCardConsumerFactory
    ) {
        var factory = new ConcurrentKafkaListenerContainerFactory<String, RecipientCardEvent>();
        factory.setConsumerFactory(recipientCardConsumerFactory);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> kafkaListenerContainerFactory(
            ConsumerFactory<String, TransactionMessage> consumerFactory,
            KafkaTemplate<String, TransactionMessage> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setBatchListener(true);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getDltTopic(),
                        record.partition()
                )
        );

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                recoverer,
                new FixedBackOff(retryProperties.getDelay(), retryProperties.getMaxAttempts())
        );
        errorHandler.setRetryListeners();

        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> dltKafkaListenerContainerFactory(
            ConsumerFactory<String, Object> consumerDltFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerDltFactory);
        return factory;
    }

    private Map<String, Object> getBaseConsumerConfig(String groupId) {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());
        config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        config.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, kafkaProperties.getMaxPullRecords());
        config.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, kafkaProperties.getFetchMaxWaitMs());
        config.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG, kafkaProperties.getFetchMinBytes());

        config.putAll(kafkaSslConfig.getSslConfigs());

        return config;
    }

    private <T> ConsumerFactory<String, T> recipientConsumerFactory(Class<T> eventType) {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getRecipientDirectoryGroupId());
        return getDefaultKafkaConsumerFactory(config, eventType);
    }

    private NewTopic compactedTopic(String name) {
        return TopicBuilder.name(name)
                .partitions(kafkaProperties.getPartitions())
                .replicas(kafkaProperties.getReplicas())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_COMPACT)
                .build();
    }

    private <T>DefaultKafkaConsumerFactory<String, T> getDefaultKafkaConsumerFactory(Map<String, Object> config, Class<T> clazz) {
        Map<String, Object> consumerConfig = new HashMap<>(config);
        consumerConfig.remove(JsonDeserializer.VALUE_DEFAULT_TYPE);
        consumerConfig.remove(JsonDeserializer.USE_TYPE_INFO_HEADERS);
        consumerConfig.remove(JsonDeserializer.TRUSTED_PACKAGES);

        JsonDeserializer<T> jsonDeserializer = new JsonDeserializer<>(clazz, objectMapper, false);
        jsonDeserializer.setUseTypeHeaders(false);

        return new DefaultKafkaConsumerFactory<>(
                consumerConfig,
                new StringDeserializer(),
                new ErrorHandlingDeserializer<>(jsonDeserializer)
        );
    }
}
