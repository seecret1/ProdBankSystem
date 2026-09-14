package com.github.seecet1.outbox_service.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public abstract class BaseOutboxEntity {

    private String id;

    private String userId;

    private String paymentId;

    private String sourceInvoiceId;

    private String destinationInvoiceId;

    private BigDecimal amount;

    private String currency;

    private String payload;

    private Instant createdAt;

    private Instant processedAt;

    private Instant publishingAt;

    private Integer retryCount;

    private String errorMessage;
}
