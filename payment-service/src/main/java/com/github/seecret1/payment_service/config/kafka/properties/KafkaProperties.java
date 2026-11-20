package com.github.seecret1.payment_service.config.kafka.properties;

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

    private String topic;

    private String innerTopic;

    private String retryTopic;

    private String groupId;

    private String retryGroupId;

    private String deliveryTopic;

    private String dltTopic;

    private String dltGroupId;

    private String recipientUsersTopic;

    private String recipientInvoicesTopic;

    private String recipientCardsTopic;

    private String recipientDirectoryGroupId;

    private Integer maxPullRecords;

    private Integer fetchMaxWaitMs = 1500;

    private Integer fetchMinBytes = 300000;

    private Integer partitions;

    private Integer replicas;

    private Integer timeoutSeconds;
}
