package com.github.seecret1.payment_service.service;

import com.github.seecret1.payment_service.dto.message.TransactionMessage;
import com.github.seecret1.payment_service.dto.payment.PaymentRequest;
import com.github.seecret1.payment_service.dto.payment.PaymentResponse;

import java.util.List;

public interface PaymentService {

    PaymentResponse create(String userId, PaymentRequest request);

    PaymentResponse getById(String userId, String paymentId);

    PaymentResponse confirm(String userId, String paymentId, String confirmationToken);

    PaymentResponse update(TransactionMessage message);

    void updateBatch(List<TransactionMessage> messages);
}
