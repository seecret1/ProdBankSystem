package com.github.seecret1.order_service.config.feign.rest;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "office-service.client")
public class OfficeServiceClientProperties {

    @NotBlank
    private String apiKey;

    @NotBlank
    private String headerName;
}
