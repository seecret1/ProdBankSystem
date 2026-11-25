package com.github.seecret1.notification_service.service;

import com.github.seecret1.notification_service.dto.NotificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public void send(
            String userId,
            NotificationResponse notification
    ) {
        try {
            messagingTemplate.convertAndSendToUser(
                    userId,
                    "/queue/notifications",
                    notification
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "Cannot deliver notification {} to connected user {}",
                    notification.id(),
                    userId,
                    exception
            );
        }
    }
}
