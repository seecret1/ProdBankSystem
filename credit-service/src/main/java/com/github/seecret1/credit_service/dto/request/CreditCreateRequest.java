package com.github.seecret1.credit_service.dto.request;

import com.github.seecret1.credit_service.entity.enums.CreditType;

import java.math.BigDecimal;

public record CreditCreateRequest(

        CreditType creditType,

        BigDecimal creditLimit,

        String currency,

        String comment

) { }
