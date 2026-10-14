package com.github.seecret1.invoice_service.dto.request;

import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CardInvoiceCreateRequest(

        @NotBlank(message = "cardId must be set")
        @Size(max = 120, message = "cardId max size is 120")
        String cardId,

        @NotNull(message = "invoiceType must be set")
        InvoiceType invoiceType,

        @NotBlank(message = "userId must be set")
        @Size(max = 120, message = "userId max size is 120")
        String userId,

        @NotBlank(message = "invoiceNumber must be set")
        @Size(max = 50, message = "invoiceNumber max size is 50")
        String invoiceNumber,

        @NotBlank(message = "currency must be set")
        @Size(min = 3, max = 3, message = "currency must be 3 chars (ISO 4217)")
        String currency,

        @NotNull(message = "balance must be set")
        @Digits(integer = 18, fraction = 2, message = "balance format invalid")
        BigDecimal balance,

        @NotNull(message = "spending limit must not be null")
        @Positive(message = "spending limit must be only positive value")
        BigDecimal spendingLimit,

        @NotNull(message = "free limit must not be null")
        @Positive(message = "free limit must be only positive value")
        BigDecimal freeLimit
) {
}
