package com.github.seecret1.notification_common.publisher;

import com.github.seecret1.notification_common.dto.NotificationRequestedEvent;

@FunctionalInterface
public interface NotificationPublisher {

    void publish(NotificationRequestedEvent event);
}
