package com.github.seecret1.order_service.entity;

import com.github.seecret1.order_service.entity.enums.CreditType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@SuperBuilder
@Table(name = "orders_credit", schema = "order_bank")
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderCredit extends BaseOrderEntity {

    @Column(name = "credit_id", nullable = false)
    String creditId;

    @Column(name = "credit_type", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    CreditType creditType;

    @Column(name = "credit_limit", nullable = false)
    BigDecimal creditLimit;

    @Column(name = "invoice_id")
    String invoiceId;

    String currency;

    BigDecimal balance;
}
