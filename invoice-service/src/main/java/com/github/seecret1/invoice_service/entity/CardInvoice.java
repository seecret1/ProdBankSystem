package com.github.seecret1.invoice_service.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.envers.Audited;

import java.io.Serializable;
import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Audited
@SuperBuilder
@Table(name = "card_invoices", schema = "invoice_bank")
@PrimaryKeyJoinColumn(name = "invoice_id", referencedColumnName = "id")
@AllArgsConstructor
@NoArgsConstructor
public class CardInvoice extends Invoice implements Serializable {

    @Column(name = "card_id", nullable = false, unique = true, length = 120)
    private String cardId;

    @Column(name = "spending_limit", nullable = false)
    private BigDecimal spendingLimit;

    @Column(name = "free_limit", nullable = false)
    private BigDecimal freeLimit;
}
