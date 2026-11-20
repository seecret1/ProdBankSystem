package com.github.seecret1.payment_service.dto.transfer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record CardTransferRequest(

        @NotBlank
        String sourceInvoiceId,

        @NotBlank
        @Pattern(regexp = "^[0-9]{12,19}$", message = "Card number must contain 12-19 digits")
        String destinationCardNumber,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotBlank
        String currency

) { }
