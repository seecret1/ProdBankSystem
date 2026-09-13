package com.github.seecet1.outbox_service.dto.message;

import com.github.seecet1.outbox_service.entity.enums.PaymentType;

import java.math.BigDecimal;

public record PaymentResponse(

        String id,

        String sourceInvoiceId,

        String destinationInvoiceId,

        BigDecimal amount,

        PaymentType type,

        String currency

) { }
