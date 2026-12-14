package com.github.seecret1.userservice.config.kafka.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaProperties {

    @NotBlank
    private String bootstrapServers;

    @NotBlank
    private String recipientUsersTopic;

    @NotBlank
    private String groupId;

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
