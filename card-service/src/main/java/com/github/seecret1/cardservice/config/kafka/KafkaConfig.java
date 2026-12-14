package com.github.seecret1.cardservice.config.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.config.kafka.properties.RetryProperties;
import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import com.github.seecret1.kafka_common.KafkaProducerSettings;
import com.github.seecret1.kafka_common.KafkaTopicFactory;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;
import org.springframework.kafka.core.KafkaAdmin.NewTopics;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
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

    private final KafkaProducerSettings kafkaProducerSettings;

    @Bean
    public NewTopics cardActionTopics(
            @Value("${app.kafka.orders-update-card:orders-update-card}") String requests,
            @Value("${app.kafka.card-action-results:card-action-results}") String results,
            @Value("${app.kafka.card-action-completed:card-action-completed}") String completed,
            @Value("${app.kafka.retry-action-results:card-retry-action-results}") String retryResult
    ) {
        return new NewTopics(
                kafkaTopicFactory.regular(requests, kafkaProperties.getPartitions(), kafkaProperties.getReplicas()),
                kafkaTopicFactory.regular(results, kafkaProperties.getPartitions(), kafkaProperties.getReplicas()),
                kafkaTopicFactory.regular(completed, kafkaProperties.getPartitions(), kafkaProperties.getReplicas()),
                kafkaTopicFactory.regular(retryResult, kafkaProperties.getPartitions(), kafkaProperties.getReplicas())
        );
    }

    @Bean
    public NewTopic cardsTopic() {
        return kafkaTopicFactory.regular(kafkaProperties.getOrderResponsesTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic retryCardsTopic() {
        return kafkaTopicFactory.retry(kafkaProperties.getRetryTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public NewTopic cardsDltTopic() {
        return kafkaTopicFactory.dlt(kafkaProperties.getDltTopic(), kafkaProperties.getPartitions(), kafkaProperties.getReplicas());
    }

    @Bean
    public ProducerFactory<String, Object> orderProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new DelegatingByTypeSerializer(Map.of(
                        byte[].class, new ByteArraySerializer(),
                        BaseMessage.class, new JsonSerializer<>(objectMapper)
                ))
        );
    }

    @Bean
    public ProducerFactory<String, OrderCardDto> orderCreateProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
    }

    @Bean
    public ProducerFactory<String, OrderUpdateCardDto> cardActionProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
    }

    @Bean
    public ProducerFactory<String, RecipientCardEvent> cardRecipientProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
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
    public KafkaTemplate<String, OrderUpdateCardDto> cardActionKafkaTemplate(
            ProducerFactory<String, OrderUpdateCardDto> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, Object> orderCardKafkaTemplate(
            ProducerFactory<String, Object> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, OrderCardDto> orderCreateKafkaTemplate(
            ProducerFactory<String, OrderCardDto> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, RecipientCardEvent> cardOutboxKafkaTemplate(
            ProducerFactory<String, RecipientCardEvent> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, BaseMessage> consumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, BaseMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, BaseMessage.class);
    }

    @Bean
    public ConsumerFactory<String, OrderUpdateCardDto> cardActionConsumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderUpdateCardDto.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, OrderUpdateCardDto.class);
    }

    @Bean
    public ConsumerFactory<String, BaseMessage> retryConsumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getRetryGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, BaseMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, BaseMessage.class);
    }

    @Bean
    public ConsumerFactory<String, OrderUpdateCardDto> cardActionRetryConsumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getRetryGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderUpdateCardDto.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, OrderUpdateCardDto.class);
    }

    @Bean
    public ConsumerFactory<String, Object> dltConsumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getDltGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, Object.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, Object.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BaseMessage> cardKafkaListenerContainerFactory(
            ConsumerFactory<String, BaseMessage> consumerFactory,
            KafkaTemplate<String, Object> orderCardKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, BaseMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCardKafkaTemplate,
                (record, exception) -> new TopicPartition(
                        kafkaProperties.getRetryTopic(),
                        record.partition()
                )
        );

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                recoverer, new FixedBackOff(0, 0)
        );
        errorHandler.setRetryListeners();

        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderUpdateCardDto> cardActionKafkaListenerContainerFactory(
            @Qualifier("cardActionConsumerFactory") ConsumerFactory<String, OrderUpdateCardDto> consumerFactory,
            @Qualifier("cardActionKafkaTemplate") KafkaTemplate<String, OrderUpdateCardDto> cardActionKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderUpdateCardDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                cardActionKafkaTemplate,
                (record, exception) -> new TopicPartition(
                        kafkaProperties.getRetryActionResultsTopic(),
                        record.partition()
                )
        );
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                recoverer, new FixedBackOff(retryProperties.getMaxInterval(), retryProperties.getMaxAttempts())
        );

        errorHandler.setRetryListeners();
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderUpdateCardDto> cardRetryActionKafkaListenerContainerFactory(
            @Qualifier("cardActionRetryConsumerFactory") ConsumerFactory<String, OrderUpdateCardDto> consumerFactory,
            @Qualifier("cardActionKafkaTemplate") KafkaTemplate<String, OrderUpdateCardDto> cardActionKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderUpdateCardDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                cardActionKafkaTemplate,
                (record, exception) -> new TopicPartition(
                        kafkaProperties.getDltTopic(),
                        record.partition()
                )
        );
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                recoverer, new FixedBackOff(retryProperties.getMaxInterval(), retryProperties.getMaxAttempts())
        );

        errorHandler.setRetryListeners();
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, BaseMessage> retryCardKafkaListenerContainerFactory(
            ConsumerFactory<String, BaseMessage> consumerFactory,
            KafkaTemplate<String, Object> orderCardKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, BaseMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCardKafkaTemplate,
                (record, exception) -> new TopicPartition(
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
    public ConcurrentKafkaListenerContainerFactory<String, Object> dltCardsKafkaListenerContainerFactory(
            ConsumerFactory<String, Object> consumerFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        return factory;
    }

    private Map<String, Object> getBaseProducerConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        kafkaProducerSettings.applyTo(config);

        config.putAll(kafkaSslConfig.getSslConfigs());

        return config;
    }

    private Map<String, Object> getBaseConsumerConfig(String groupId) {
        Map<String, Object> config = new HashMap<>();
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaProperties.getBootstrapServers());
        config.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        config.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, kafkaProperties.getMaxPollRecords());

        config.putAll(kafkaSslConfig.getSslConfigs());

        return config;
    }

    private <T>DefaultKafkaConsumerFactory<String, T> getDefaultKafkaConsumerFactory(
            Map<String, Object> config,
            Class<T> clazz
    ) {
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
