package com.github.seecret1.payment_service.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@Builder
@Entity
@Audited
@Table(name = "payment_security_settings", schema = "payment_bank")
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSecuritySettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "user_id", nullable = false, unique = true)
    private String userId;

    @Column(name = "transfer_confirmation_enabled", nullable = false)
    private boolean transferConfirmationEnabled;

    @Column(name = "confirmation_threshold", precision = 18, scale = 2)
    private BigDecimal confirmationThreshold;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}