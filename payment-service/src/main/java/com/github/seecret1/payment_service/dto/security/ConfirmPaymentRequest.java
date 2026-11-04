package com.github.seecret1.payment_service.dto.security;

import jakarta.validation.constraints.NotBlank;

public record ConfirmPaymentRequest(

        @NotBlank
        String confirmationToken

) { }
