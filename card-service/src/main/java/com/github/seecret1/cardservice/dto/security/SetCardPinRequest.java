package com.github.seecret1.cardservice.dto.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SetCardPinRequest(

        @NotBlank
        @Pattern(regexp = "\\d{4}", message = "PIN must contain exactly four digits")
        String newPin

) { }
