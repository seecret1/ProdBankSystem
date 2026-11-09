package com.github.seecret1.payment_service.dto.payment;

import com.github.seecret1.payment_service.entity.enums.PaymentStatus;

public record PaymentStatusUpdate(

        String paymentId,

        PaymentStatus status

) { }
