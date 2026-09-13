package com.github.seecet1.outbox_service.entity;

import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import com.github.seecet1.outbox_service.entity.enums.PaymentType;
import com.github.seecet1.outbox_service.entity.enums.TransactionStatus;
import com.github.seecet1.outbox_service.entity.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@Entity
@Table(name = "transactions_outbox", schema = "transaction_bank")
@AllArgsConstructor
@NoArgsConstructor
public class TransactionOutbox extends BaseOutboxEntity {

    private String transactionId;

    @Enumerated(EnumType.STRING)
    private OutboxMessageType messageType;

    @Enumerated(EnumType.STRING)
    private PaymentType paymentType;

    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    private TransactionStatus status;

    @Enumerated(EnumType.STRING)
    private TransactionType eventType;
}
