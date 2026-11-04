package com.github.seecret1.payment_service.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "card-service.client")
public class CardSecurityClientProperties {

    private String apiKey = "your-internal-api-key";

    private String xInternalKey = "X-Internal-Api-Key";
}
