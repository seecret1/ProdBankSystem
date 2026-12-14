package com.github.seecret1.notification_service.entity;

import com.github.seecret1.notification_service.entity.enums.MessageDeliveryStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "email_deliveries", schema = "notification_bank")
public class EmailDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "notification_id", nullable = false)
    private String notificationId;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MessageDeliveryStatus status;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    public void markPublished() {
        status = MessageDeliveryStatus.PUBLISHED;
    }

    public void markSent(Instant now) {
        status = MessageDeliveryStatus.SENT;
        sentAt = now;
        lastError = null;
    }
}
