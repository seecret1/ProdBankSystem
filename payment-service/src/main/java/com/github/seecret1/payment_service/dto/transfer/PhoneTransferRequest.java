package com.github.seecret1.payment_service.dto.transfer;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record PhoneTransferRequest(

        @NotBlank
        String sourceInvoiceId,

        @NotBlank
        @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Phone number must contain 10-15 digits")
        String destinationPhone,

        @NotNull
        @DecimalMin(value = "0.01")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @NotBlank
        String currency

) { }
