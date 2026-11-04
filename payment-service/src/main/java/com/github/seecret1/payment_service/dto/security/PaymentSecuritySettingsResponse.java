package com.github.seecret1.payment_service.dto.security;

import java.math.BigDecimal;

public record PaymentSecuritySettingsResponse(

        boolean transferConfirmationEnabled,

        BigDecimal confirmationThreshold

) { }
