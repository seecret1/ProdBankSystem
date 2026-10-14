package com.github.seecret1.order_service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Data
@Component
@ConfigurationProperties(prefix = "app.credits")
public class CreditLimitsConfig {

    private BigDecimal maxLimit = new BigDecimal("500000");
}
