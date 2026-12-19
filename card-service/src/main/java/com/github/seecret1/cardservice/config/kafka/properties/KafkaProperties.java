package com.github.seecret1.cardservice.config.kafka.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Component
@Validated
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaProperties {

    @NotBlank
    private String bootstrapServers;

    @NotBlank
    private String orderResponsesTopic;

    @NotBlank
    private String ordersUpdateCard;

    @NotBlank
    private String cardActionCompleted;

    @NotBlank
    private String retryTopic;

    @NotBlank
    private String retryActionResultsTopic;

    @NotBlank
    private String orderRequestsTopic;

    @NotBlank
    private String groupId;

    @NotBlank
    private String retryGroupId;

    @NotBlank
    private String dltTopic;

    @NotBlank
    private String dltGroupId;

    @NotBlank
    private String recipientCardsTopic;

    @Positive
    @NotNull
    private Integer maxPollRecords;

    @Positive
    @NotNull
    private Integer partitions;

    @Positive
    @NotNull
    private Integer replicas;

    @Positive
    @NotNull
    private Integer timeoutSeconds;
}
