package com.github.seecret1.invoice_service.entity;

import com.github.seecret1.invoice_service.entity.enums.CreditInvoiceType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.envers.Audited;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Audited
@SuperBuilder
@Table(name = "credit_invoices", schema = "invoice_bank")
@AllArgsConstructor
@NoArgsConstructor
public class CreditInvoice extends BaseInvoiceEntity {

    @Column(name = "card_id")
    private String cardId;

    @Column(name = "credit_id", nullable = false, unique = true)
    private String creditId;

    @Enumerated(EnumType.STRING)
    @Column(name = "credit_invoice_type", nullable = false)
    private CreditInvoiceType creditInvoiceType;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "operation_id", referencedColumnName = "id")
    private Operation operation;

    @Column(name = "credit_limit", nullable = false)
    private BigDecimal creditLimit;

    @Column(name = "available_credit", nullable = false)
    private BigDecimal availableCredit;

    @Column(name = "used_amount", nullable = false)
    private BigDecimal usedAmount;
}
