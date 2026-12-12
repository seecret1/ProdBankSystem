package com.github.seecret1.notification_service.service;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;
import com.github.seecret1.notification_service.config.NotificationTemplateProperties;
import com.github.seecret1.notification_service.dto.NotificationContent;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotificationContentResolver {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([a-zA-Z0-9_.-]+)}");

    private final NotificationTemplateProperties properties;

    public NotificationContentResolver(NotificationTemplateProperties properties) {
        this.properties = properties;
    }

    public NotificationContent resolve(NotificationRequestedEvent event) {
        NotificationTemplateProperties.Template template = null;
        if (!StringUtils.hasText(event.title()) || !StringUtils.hasText(event.body())) {
            template = properties.templates().get(event.type());
            if (template == null) {
                throw new IllegalArgumentException(
                        "Notification template is not configured for type " + event.type()
                );
            }
        }

        String titleTemplate = StringUtils.hasText(event.title())
                ? event.title()
                : template.title();
        String bodyTemplate = StringUtils.hasText(event.body())
                ? event.body()
                : template.body();
        String title = render(titleTemplate, event.data());
        String body = render(bodyTemplate, event.data());
        return new NotificationContent(title, body);
    }

    private String render(String template, Map<String, String> values) {
        Map<String, String> safeValues = values == null ? Map.of() : values;
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = safeValues.get(key);
            if (value == null) {
                throw new IllegalArgumentException(
                        "Notification template argument is missing: " + key
                );
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
