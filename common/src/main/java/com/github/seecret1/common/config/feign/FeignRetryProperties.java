package com.github.seecret1.common.config.feign;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.feign.retry")
public class FeignRetryProperties {

    @NotNull
    private Duration initialDelay = Duration.ofMillis(200);

    @NotNull
    private Duration maxDelay = Duration.ofSeconds(1);

    @Min(1)
    private int maxAttempts = 3;
}
