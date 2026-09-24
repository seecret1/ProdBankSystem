package com.github.seecret1.credit_service.dto.request;

import com.github.seecret1.credit_service.entity.enums.CreditType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreditCreateRequest(

        @NotNull(message = "creditType must be set")
        CreditType creditType,

        @NotNull(message = "creditLimit must be set")
        @Positive(message = "creditLimit must be positive")
        BigDecimal creditLimit,

        @NotBlank(message = "currency must be set")
        @Pattern(regexp = "[A-Z]{3}", message = "currency must be a three-letter ISO 4217 code")
        String currency,

        String comment

) { }
