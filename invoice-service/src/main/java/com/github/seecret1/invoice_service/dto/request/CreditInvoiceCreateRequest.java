package com.github.seecret1.invoice_service.dto.request;

import com.github.seecret1.invoice_service.entity.enums.CreditType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreditInvoiceCreateRequest(

        @NotBlank(message = "creditId must be set")
        @Size(max = 120, message = "creditId max size is 120")
        String creditId,

        @NotNull(message = "creditType must be set")
        CreditType creditType,

        @NotBlank(message = "userId must be set")
        @Size(max = 120, message = "userId max size is 120")
        String userId,

        @NotBlank(message = "invoiceNumber must be set")
        @Size(max = 50, message = "invoiceNumber max size is 50")
        String invoiceNumber,

        @NotBlank(message = "currency must be set")
        @Size(min = 3, max = 3, message = "currency must be 3 chars (ISO 4217)")
        String currency,

        @NotNull(message = "creditLimit must be set")
        @Positive(message = "creditLimit must be only positive value")
        BigDecimal creditLimit

) {
}
