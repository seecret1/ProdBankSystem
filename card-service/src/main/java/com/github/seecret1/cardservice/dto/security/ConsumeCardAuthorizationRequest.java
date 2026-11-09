package com.github.seecret1.cardservice.dto.security;

import com.github.seecret1.cardservice.entity.enums.CardOperationType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ConsumeCardAuthorizationRequest(

        @NotBlank
        String token,

        @NotBlank
        String userId,

        @NotNull
        CardOperationType operationType,

        @NotNull
        @DecimalMin(value = "0.01")
        BigDecimal amount,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}")
        String currency

) { }
