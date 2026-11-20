package com.github.seecret1.invoice_service.dto.response;

import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;

import java.math.BigDecimal;

public record InvoiceResponse(

        String id,

        String cardId,

        InvoiceType productType,

        String invoiceNumber,

        String currency,

        InvoiceStatus status,

        BigDecimal balance,

        Boolean deleted,

        BigDecimal availableAmount,

        BigDecimal creditLimit,

        BigDecimal availableCredit,

        BigDecimal usedAmount,

        BigDecimal spendingLimit,

        BigDecimal freeLimit
) {
    public InvoiceResponse(
            String id,
            String cardId,
            InvoiceType productType,
            String invoiceNumber,
            String currency,
            InvoiceStatus status,
            BigDecimal balance,
            Boolean deleted
    ) {
        this(id, cardId, productType, invoiceNumber, currency, status, balance, deleted,
                balance, null, null, null, null, null);
    }
}
