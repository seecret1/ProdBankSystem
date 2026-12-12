package com.github.seecret1.notification_service.dto;

public record EmailSendCommand(

        String deliveryId,

        String notificationId,

        String recipient,

        String subject,

        String body

) { }
