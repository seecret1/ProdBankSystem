package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.dto.payment.PaymentResponse;
import com.github.seecret1.payment_service.entity.Payment;

public interface OutboxService {

    void saveOutbox(Payment payment, PaymentResponse paymentResponse);
}
