package com.github.seecret1.notification_service.dto;

public record CreateNotificationResult(

        NotificationResponse notification,

        boolean created

) { }
