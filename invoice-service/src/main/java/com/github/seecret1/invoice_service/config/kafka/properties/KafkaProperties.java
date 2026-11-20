package com.github.seecret1.invoice_service.config.kafka.properties;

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

    private String retryTopic;

    private String invoiceActionsTopic;

    private String invoiceActionsRetryTopic;

    private String invoiceActionResults;

    private String invoiceTransactionTopic;

    private String invoiceTransactionRetryTopic;

    private String requestTopic;

    private String requestRetryTopic;

    private String translateTopic;

    private String transactionResponseTopic;

    private String responseOrdersTopic;

    private String ordersTopic;

    private String groupId;

    private String retryGroupId;

    private String deliveryTopic;

    private String invoiceCreateErrorTopic;

    private String invoiceActionsErrorTopic;

    private String requestErrorTopic;

    private String transactionErrorTopic;

    private String errorGroupId;

    private String recipientInvoicesTopic = "recipient-primary-invoices";

    private Integer maxPullRecords;

    private Integer fetchMaxWaitMs = 1500;

    private Integer fetchMinBytes = 300000;

    private Integer partitions;

    private Integer replicas;

    private Integer timeoutSeconds;
}
