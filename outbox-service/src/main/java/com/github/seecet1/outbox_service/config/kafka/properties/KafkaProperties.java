package com.github.seecet1.outbox_service.config.kafka.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaProperties {

    private String bootstrapServers;

    private String innerTopic;

    private String retryTopic;

    private String transactionTopic;

    private String invoiceTopic;

    private String paymentTopic;

    private String responseTopic;

    private String groupId;

    private String retryGroupId;

    private String deliveryTopic;

    private String dltTopic;

    private String dltGroupId;

    private Integer maxPullRecords;

    private Integer partitions;

    private Integer replicas;

    private Integer timeoutSeconds;
}
