package com.github.seecret1.credit_service.entity;


import com.github.seecret1.common.entity.BaseEntity;
import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.entity.enums.CreditType;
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
@Table(name = "credits", schema = "credit_bank")
@AllArgsConstructor
@NoArgsConstructor
public class Credit extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "invoice_id", unique = true)
    private String invoiceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CreditStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "credit_type", nullable = false)
    private CreditType creditType;

    @Column(name = "currency", nullable = false)
    private String currency;

    @Column(name = "credit_limit", nullable = false)
    private BigDecimal creditLimit;

    @Column(name = "available_credit", nullable = false)
    private BigDecimal availableCredit;

    @Column(name = "used_amount", nullable = false)
    private BigDecimal usedAmount;
}
