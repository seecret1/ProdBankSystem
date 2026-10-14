package com.github.seecret1.cardservice.entity;

import com.github.seecret1.cardservice.entity.enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@Builder
@Entity
@Table(name = "card_action_requests", schema = "card_bank")
@NoArgsConstructor
@AllArgsConstructor
public class CardActionRequest {

    @Id
    private String id;

    private String cardId;

    private String userId;

    private String invoiceId;

    @Enumerated(EnumType.STRING)
    private CardType cardType;

    @Enumerated(EnumType.STRING)
    private CardAction action;

    private LocalDate dateExpiry;

    @Enumerated(EnumType.STRING)
    private CardActionStatus status;

    private String message;

    private Instant createdAt;
}
