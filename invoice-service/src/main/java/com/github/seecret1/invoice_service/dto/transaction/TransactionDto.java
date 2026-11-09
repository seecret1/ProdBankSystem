package com.github.seecret1.invoice_service.dto.transaction;

import com.github.seecret1.invoice_service.entity.enums.TransactionStatus;
import com.github.seecret1.invoice_service.entity.enums.TransactionType;

import java.math.BigDecimal;

public record TransactionDto(

        String id,

        String userId,

        String paymentId,

        String sourceInvoiceId,

        String destinationInvoiceId,

        BigDecimal amount,

        String currency,

        TransactionType transactionType,

        TransactionStatus status

) {
    public TransactionDto(
            String userId,
            String paymentId,
            String sourceInvoiceId,
            String destinationInvoiceId,
            BigDecimal amount,
            String currency,
            TransactionType transactionType,
            TransactionStatus status
    ) {
        this(null, userId, paymentId, sourceInvoiceId, destinationInvoiceId,
                amount, currency, transactionType, status);
    }
}
