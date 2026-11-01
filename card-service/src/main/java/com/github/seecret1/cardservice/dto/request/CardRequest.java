package com.github.seecret1.cardservice.dto.request;

import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.entity.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CardRequest (

    @NotNull(message = "Card type must be set!")
    CardType type,

    @NotNull(message = "Payment system must be set!")
    PaymentSystem paymentSystem,

    @NotBlank(message = "Currency must be set!")
    @Pattern(regexp = "[A-Z]{3}", message = "Currency must be a three-letter ISO code")
    String currency,

    @NotNull(message = "Balance must be set!")
    @PositiveOrZero(message = "Balance can't be negative value!")
    BigDecimal balance,

    @NotNull(message = "Receiving method must be set!")
    CardReceivingMethod receivingMethod,

    @Valid
    CardDeliveryRequest cardDeliveryRequest,

    @Size(max = 255, message = "Max size message in {max} symbols")
    String comment

) {

    @AssertTrue(message = "Delivery request must be set for courier delivery and personal cards")
    public boolean isDeliveryRequestValid() {
        boolean deliveryRequired = receivingMethod == CardReceivingMethod.DELIVERY_COURIER
                || receivingMethod == CardReceivingMethod.OFFICE;
        return !deliveryRequired || cardDeliveryRequest != null;
    }
}
