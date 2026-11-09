package com.github.seecret1.payment_service.dto.payment;

import com.github.seecret1.payment_service.entity.enums.PaymentType;
import com.github.seecret1.payment_service.entity.enums.PaymentStatus;

import java.math.BigDecimal;

public record PaymentResponse(

        String id,

        String sourceInvoiceId,

        String destinationInvoiceId,

        BigDecimal amount,

        PaymentType type,

        String currency,

        PaymentStatus status,

        boolean confirmationRequired,

        String confirmationToken

) {
    public PaymentResponse(
            String id,
            String sourceInvoiceId,
            String destinationInvoiceId,
            BigDecimal amount,
            PaymentType type,
            String currency
    ) {
        this(
                id,
                sourceInvoiceId,
                destinationInvoiceId,
                amount,
                type,
                currency,
                PaymentStatus.CREATED,
                false,
                null
        );
    }
}
