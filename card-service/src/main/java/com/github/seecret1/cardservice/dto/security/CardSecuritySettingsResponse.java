package com.github.seecret1.cardservice.dto.security;

import java.time.Instant;

public record CardSecuritySettingsResponse(

        boolean pinConfigured,

        boolean requirePinForPayment,

        boolean requirePinForWithdrawal,

        boolean requirePinForDeposit,

        boolean locked,

        Instant lockedUntil

) { }
