package com.github.seecret1.cardservice.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;

import java.time.LocalDate;

@JsonTypeInfo(use = JsonTypeInfo.Id.CLASS, include = JsonTypeInfo.As.PROPERTY, property = "@class")
public record CardResponse (

    String number,

    CardType type,

    PaymentSystem paymentSystem,

    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate dateActivation,

    @JsonFormat(pattern = "yyyy-MM-dd")
    LocalDate dateExpiry,

    CardStatus status,

    String userId,
    String id,
    String invoiceId

) {
    public CardResponse(String number, CardType type, PaymentSystem paymentSystem, LocalDate dateActivation,
                        LocalDate dateExpiry, CardStatus status, String userId) {
        this(number, type, paymentSystem, dateActivation, dateExpiry, status, userId, null, null);
    }
}
