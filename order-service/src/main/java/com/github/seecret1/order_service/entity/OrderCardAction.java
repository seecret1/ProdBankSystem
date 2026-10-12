package com.github.seecret1.order_service.entity;

import com.github.seecret1.order_service.entity.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "orders_card_action", schema = "order_bank")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderCardAction implements Serializable {

    @Id
    private String id;

    private String orderId;

    private String cardId;

    private String invoiceId;

    private String userId;

    private String cardType;

    @Enumerated(EnumType.STRING)
    private CardAction action;

    private LocalDate dateExpiry;

    @Enumerated(EnumType.STRING)
    private CardActionStage stage;

    @Enumerated(EnumType.STRING)
    private CardActionStatus status;

    private String message;

    private Instant createdAt;
}
