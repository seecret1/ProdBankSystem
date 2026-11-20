package com.github.seecret1.cardservice.dto.recipient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CardRecipientRequest(

        @NotBlank
        @Pattern(regexp = "^[0-9]{12,19}$", message = "Card number must contain 12-19 digits")
        String cardNumber

) { }
