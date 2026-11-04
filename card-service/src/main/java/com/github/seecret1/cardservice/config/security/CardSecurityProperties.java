package com.github.seecret1.cardservice.config.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "card-security")
public class CardSecurityProperties {

    private String pinPepper;

    private int maxPinAttempts;

    private Duration pinLockDuration;

    private Duration authorizationTtl;

    private String internalApiKey;
}
