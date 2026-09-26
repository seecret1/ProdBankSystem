package com.github.seecret1.cardservice.dto.request;

import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CardRequest (

    @NotNull(message = "Card type must be set!")
    CardType type,

    @NotNull(message = "Payment system must be set!")
    PaymentSystem paymentSystem,

    String currency,

    @PositiveOrZero(message = "Balance can't be negative value!")
    BigDecimal balance,

    @NotNull(message = "Receiving method must be set!")
    CardReceivingMethod receivingMethod,

    CardDeliveryRequest cardDeliveryRequest,

    @Size(max = 255, message = "Max size message in {max} symbols")
    String comment

) { }
