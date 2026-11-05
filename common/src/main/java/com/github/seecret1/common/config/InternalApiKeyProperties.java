package com.github.seecret1.common.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "internal-api")
public record InternalApiKeyProperties(

        @NotBlank
        String apiKey,

        @NotBlank
        String headerName

) { }
