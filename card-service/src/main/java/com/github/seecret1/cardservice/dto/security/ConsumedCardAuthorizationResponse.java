package com.github.seecret1.cardservice.dto.security;

public record ConsumedCardAuthorizationResponse(

        String cardId,

        String invoiceId

) { }
