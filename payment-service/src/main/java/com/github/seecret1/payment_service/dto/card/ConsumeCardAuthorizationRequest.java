package com.github.seecret1.payment_service.dto.card;

import com.github.seecret1.payment_service.entity.enums.PaymentType;

import java.math.BigDecimal;

public record ConsumeCardAuthorizationRequest(

        String token,

        String userId,

        PaymentType operationType,

        BigDecimal amount,

        String currency

) { }
