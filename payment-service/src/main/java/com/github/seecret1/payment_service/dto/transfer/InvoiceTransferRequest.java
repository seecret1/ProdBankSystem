package com.github.seecret1.payment_service.dto.transfer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record InvoiceTransferRequest(

        @NotBlank
        String sourceInvoiceId,

        @NotBlank
        String destinationInvoiceId,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotBlank
        String currency
) {
}
