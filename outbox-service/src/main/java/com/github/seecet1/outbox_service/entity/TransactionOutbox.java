package com.github.seecet1.outbox_service.entity;

import com.github.seecet1.outbox_service.entity.enums.OutboxMessageType;
import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import com.github.seecet1.outbox_service.entity.enums.PaymentType;
import com.github.seecet1.outbox_service.entity.enums.TransactionStatus;
import com.github.seecet1.outbox_service.entity.enums.TransactionType;
import lombok.*;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class TransactionOutbox extends BaseOutboxEntity {

    private String transactionId;

    private OutboxMessageType messageType;

    private PaymentType paymentType;

    private PaymentStatus paymentStatus;

    private TransactionStatus status;

    private TransactionType eventType;
}
