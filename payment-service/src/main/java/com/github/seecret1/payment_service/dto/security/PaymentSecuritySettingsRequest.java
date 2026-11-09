package com.github.seecret1.payment_service.dto.security;

import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;

public record PaymentSecuritySettingsRequest(

        boolean transferConfirmationEnabled,

        @DecimalMin(value = "0.01")
        BigDecimal confirmationThreshold

) { }
