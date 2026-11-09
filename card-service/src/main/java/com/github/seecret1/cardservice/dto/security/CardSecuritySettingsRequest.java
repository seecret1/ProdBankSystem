package com.github.seecret1.cardservice.dto.security;

public record CardSecuritySettingsRequest(

        boolean requirePinForPayment

) { }
