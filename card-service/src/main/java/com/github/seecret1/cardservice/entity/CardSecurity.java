package com.github.seecret1.cardservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import org.hibernate.envers.NotAudited;

import java.time.Instant;

@Getter
@Setter
@Builder
@Entity
@Audited
@Table(name = "card_security", schema = "card_bank")
@NoArgsConstructor
@AllArgsConstructor
public class CardSecurity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "card_id", nullable = false, unique = true)
    private String cardId;

    @Column(name = "pin_hash")
    @NotAudited
    private String pinHash;

    @Column(name = "require_pin_for_payment", nullable = false)
    private boolean requirePinForPayment;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
