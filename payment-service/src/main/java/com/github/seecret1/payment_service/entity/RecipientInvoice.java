package com.github.seecret1.payment_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(
        name = "recipient_invoices",
        schema = "payment_bank",
        uniqueConstraints = @UniqueConstraint(name = "uk_recipient_invoices_user_currency",
                columnNames = {"user_id", "currency"})
)
public class RecipientInvoice {

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "primary_invoice_id")
    private String primaryInvoiceId;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "event_version", nullable = false)
    private long eventVersion;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
