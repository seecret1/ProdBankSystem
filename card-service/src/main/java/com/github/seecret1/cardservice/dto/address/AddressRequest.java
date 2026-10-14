package com.github.seecret1.cardservice.dto.address;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(

        @NotBlank
        @Size(max = 255)
        String address,

        @NotBlank
        @Size(max = 20)
        String zipCode,

        @NotBlank
        @Size(max = 100)
        String city,

        @NotBlank
        @Pattern(regexp = "[A-Z]{3}", message = "Country code must be a three-letter ISO code")
        String countryCode

) {
}
