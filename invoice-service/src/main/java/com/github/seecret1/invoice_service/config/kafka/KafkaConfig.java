package com.github.seecret1.invoice_service.config.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.invoice_service.config.kafka.properties.RetryProperties;
import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.kafka_common.KafkaTopicFactory;
import com.github.seecret1.kafka_common.KafkaProducerSettings;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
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

    private final KafkaTopicFactory kafkaTopicFactory;

    private final KafkaProperties kafkaProperties;

    private final RetryProperties retryProperties;

    private final KafkaSslConfig kafkaSslConfig;

    private final ObjectMapper objectMapper;

    private final KafkaProducerSettings kafkaProducerSettings;

    @Bean
    public NewTopic invoiceTopic() {
        return regularTopic(kafkaProperties.getTopic());
    }

    @Bean
    public NewTopic retryTopic() {
        return retryTopic(kafkaProperties.getRetryTopic());
    }

    @Bean
    public NewTopic invoiceActionTopic() {
        return regularTopic(kafkaProperties.getInvoiceActionsTopic());
    }

    @Bean
    public NewTopic invoiceActionRetryTopic() {
        return retryTopic(kafkaProperties.getInvoiceActionsRetryTopic());
    }

    @Bean
    public NewTopic invoiceTransactionTopic() {
        return regularTopic(kafkaProperties.getInvoiceTransactionTopic());
    }

    @Bean
    public NewTopic invoiceTransactionRetryTopic() {return retryTopic(kafkaProperties.getInvoiceTransactionRetryTopic());}

    @Bean
    public NewTopic requestTopic() {
        return regularTopic(kafkaProperties.getRequestTopic());
    }

    @Bean
    public NewTopic requestRetryTopic() {
        return retryTopic(kafkaProperties.getRequestRetryTopic());
    }

    @Bean
    public NewTopic invoiceCreateErrorTopic() {
        return dltTopic(kafkaProperties.getInvoiceCreateErrorTopic());
    }

    @Bean
    public NewTopic invoiceActionsErrorTopic() {
        return dltTopic(kafkaProperties.getInvoiceActionsErrorTopic());
    }

    @Bean
    public NewTopic requestErrorTopic() {
        return dltTopic(kafkaProperties.getRequestErrorTopic());
    }

    @Bean
    public NewTopic transactionErrorTopic() {
        return dltTopic(kafkaProperties.getTransactionErrorTopic());
    }

    @Bean
    public NewTopic recipientInvoicesTopic() {
        return TopicBuilder.name(kafkaProperties.getRecipientInvoicesTopic())
                .partitions(kafkaProperties.getPartitions())
                .replicas(kafkaProperties.getReplicas())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_COMPACT)
                .build();
    }

    private NewTopic regularTopic(String name) {
        return kafkaTopicFactory.regular(
                name,
                kafkaProperties.getPartitions(),
                kafkaProperties.getReplicas()
        );
    }

    private NewTopic retryTopic(String name) {
        return kafkaTopicFactory.retry(
                name,
                kafkaProperties.getPartitions(),
                kafkaProperties.getReplicas()
        );
    }

    private NewTopic dltTopic(String name) {
        return kafkaTopicFactory.dlt(
                name,
                kafkaProperties.getPartitions(),
                kafkaProperties.getReplicas()
        );
    }

    @Bean
    public ProducerFactory<String, TransactionMessage> transactionProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
    }

    @Bean
    public ProducerFactory<String, BaseMessage> orderProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
    }

    @Bean
    public ProducerFactory<String, OrderInvoiceDto> orderInvoiceProducerFactory() {
        return new DefaultKafkaProducerFactory<>(
                getBaseProducerConfig(),
                new StringSerializer(),
                new JsonSerializer<>(objectMapper)
        );
    }

    @Bean
    public ProducerFactory<String, Object> orderDltProducerFactory() {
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
    public KafkaTemplate<String, TransactionMessage> transactionKafkaTemplate(
            ProducerFactory<String, TransactionMessage> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, BaseMessage> orderKafkaTemplate(
            ProducerFactory<String, BaseMessage> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, OrderInvoiceDto> orderInvoiceKafkaTemplate(
            ProducerFactory<String, OrderInvoiceDto> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public KafkaTemplate<String, Object> orderDltKafkaTemplate(
            ProducerFactory<String, Object> producerFactory
    ) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    public ConsumerFactory<String, TransactionMessage> consumerTransactionMessageFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, TransactionMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, TransactionMessage.class);
    }

    @Bean
    public ConsumerFactory<String, TransactionMessage> consumerTransactionMessageRetryFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getRetryGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, TransactionMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, TransactionMessage.class);
    }

    @Bean
    public ConsumerFactory<String, BaseMessage> consumerBaseMessageFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, BaseMessage.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, BaseMessage.class);
    }

    @Bean
    public ConsumerFactory<String, OrderInvoiceDto> consumerFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderInvoiceDto.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, OrderInvoiceDto.class);
    }

    @Bean
    public ConsumerFactory<String, OrderInvoiceDto> consumerRetryFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getRetryGroupId());
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderInvoiceDto.class.getName());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);

        return getDefaultKafkaConsumerFactory(config, OrderInvoiceDto.class);
    }

    @Bean
    public ConsumerFactory<String, OrderInvoiceDto> consumerOrderErrorFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getErrorGroupId());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, OrderInvoiceDto.class.getName());

        return getDefaultKafkaConsumerFactory(config, OrderInvoiceDto.class);
    }

    @Bean
    public ConsumerFactory<String, TransactionMessage> consumerTransactionErrorFactory() {
        Map<String, Object> config = getBaseConsumerConfig(kafkaProperties.getErrorGroupId());
        config.put(JsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        config.put(JsonDeserializer.VALUE_DEFAULT_TYPE, TransactionMessage.class.getName());

        return getDefaultKafkaConsumerFactory(config, TransactionMessage.class);
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> orderCreateInvoiceKafkaListenerContainerFactory(
            @Qualifier("consumerFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getRetryTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> orderCreateInvoiceRetryKafkaListenerContainerFactory(
            @Qualifier("consumerRetryFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getInvoiceCreateErrorTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> invoiceActionKafkaListenerContainerFactory(
            @Qualifier("consumerFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getInvoiceActionsRetryTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> invoiceActionRetryKafkaListenerContainerFactory(
            @Qualifier("consumerRetryFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getInvoiceActionsErrorTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> transactionKafkaListenerContainerFactory(
            @Qualifier("consumerTransactionMessageFactory")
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
                        kafkaProperties.getInvoiceTransactionRetryTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> transactionRetryKafkaListenerContainerFactory(
            @Qualifier("consumerTransactionMessageRetryFactory")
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
                        kafkaProperties.getTransactionErrorTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> orderRequestKafkaListenerContainerFactory(
            @Qualifier("consumerFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getRequestRetryTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> orderRequestRetryKafkaListenerContainerFactory(
            @Qualifier("consumerRetryFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerFactory,
            KafkaTemplate<String, OrderInvoiceDto> orderCreateKafkaTemplate
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);

        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                orderCreateKafkaTemplate,
                (record, exception) -> new org.apache.kafka.common.TopicPartition(
                        kafkaProperties.getRequestErrorTopic(),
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
    public ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> orderErrorKafkaListenerContainerFactory(
            @Qualifier("consumerOrderErrorFactory")
            ConsumerFactory<String, OrderInvoiceDto> consumerErrorFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, OrderInvoiceDto> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerErrorFactory);
        factory.setBatchListener(false);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
        return factory;
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> transactionErrorKafkaListenerContainerFactory(
            @Qualifier("consumerTransactionErrorFactory")
            ConsumerFactory<String, TransactionMessage> consumerErrorFactory
    ) {
        ConcurrentKafkaListenerContainerFactory<String, TransactionMessage> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerErrorFactory);
        factory.setBatchListener(false);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.RECORD);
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
        config.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, kafkaProperties.getMaxPullRecords());
        config.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, kafkaProperties.getFetchMaxWaitMs());
        config.put(ConsumerConfig.FETCH_MIN_BYTES_CONFIG, kafkaProperties.getFetchMinBytes());

        config.putAll(kafkaSslConfig.getSslConfigs());

        return config;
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
