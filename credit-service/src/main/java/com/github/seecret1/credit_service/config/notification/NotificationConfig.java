package com.github.seecret1.credit_service.config.notification;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(NotificationTypeProperties.class)
public class NotificationConfig {
}
