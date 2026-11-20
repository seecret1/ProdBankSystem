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
import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "recipient_cards", schema = "payment_bank")
public class RecipientCard {

    @Id
    @Column(name = "card_id", nullable = false)
    private String cardId;

    @Column(name = "card_lookup_key", unique = true, nullable = false, length = 64)
    private String cardLookupKey;

    @Column(name = "invoice_id")
    private String invoiceId;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "date_expiry")
    private LocalDate dateExpiry;

    @Column(name = "event_version", nullable = false)
    private long eventVersion;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
