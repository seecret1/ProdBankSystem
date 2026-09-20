package com.github.seecret1.credit_service.dto.response;

import com.github.seecret1.credit_service.entity.enums.CreditStatus;
import com.github.seecret1.credit_service.entity.enums.CreditType;

import java.math.BigDecimal;

public record CreditResponse(

        String id,

        CreditStatus status,

        CreditType creditType,

        String currency,

        BigDecimal creditLimit,

        BigDecimal availableCredit,

        BigDecimal usedAmount
) { }