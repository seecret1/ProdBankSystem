package com.github.seecet1.outbox_service.entity;

import com.github.seecet1.outbox_service.entity.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class InvoiceOutbox extends BaseOutboxEntity {

    private String invoiceId;

    private PaymentStatus status;
}
