package com.github.seecret1.cardservice.dto.request;

import com.github.seecret1.cardservice.dto.address.AddressRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CardDeliveryRequest(

        @NotNull(message = "Planned delivery time must be set!")
        @Future(message = "Planned delivery time must be in the future")
        Instant plannedDeliveryTime,

        @NotNull(message = "Address must be set!")
        @Valid
        AddressRequest address

) { }
