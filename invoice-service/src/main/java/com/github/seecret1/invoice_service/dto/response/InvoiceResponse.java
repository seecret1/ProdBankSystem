package com.github.seecret1.invoice_service.dto.response;

import com.github.seecret1.invoice_service.entity.enums.CardType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;

import java.math.BigDecimal;

public record InvoiceResponse(

        String id,

        String cardId,

        CardType cardType,

        String invoiceNumber,

        String currency,

        InvoiceStatus status,

        BigDecimal balance,

        Boolean deleted
) { }
