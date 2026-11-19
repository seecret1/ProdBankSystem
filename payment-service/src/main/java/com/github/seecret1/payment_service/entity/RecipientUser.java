package com.github.seecret1.payment_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "recipient_users", schema = "payment_bank")
public class RecipientUser {

    @Id
    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "phone_lookup_key", unique = true, length = 64)
    private String phoneLookupKey;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "event_version", nullable = false)
    private long eventVersion;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
