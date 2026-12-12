package com.github.seecret1.cardservice.config.notification;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(NotificationTypeProperties.class)
public class NotificationConfig {
}
