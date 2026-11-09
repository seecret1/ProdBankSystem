package com.github.seecret1.payment_service.dto.card;

public record ConsumedCardAuthorizationResponse(

        String cardId,

        String invoiceId

) { }
