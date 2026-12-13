package com.github.seecret1.notification_service.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        NotificationTemplateProperties.class,
        NotificationMailProperties.class
})
public class NotificationTemplateConfig {
}
