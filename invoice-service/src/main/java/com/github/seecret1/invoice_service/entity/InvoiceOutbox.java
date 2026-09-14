package com.github.seecret1.invoice_service.entity;

import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@Entity
@Table(name = "invoices_outbox", schema = "invoice_bank")
@AllArgsConstructor
@NoArgsConstructor
public class InvoiceOutbox extends BaseOutboxEntity {

    private String invoiceId;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
}
