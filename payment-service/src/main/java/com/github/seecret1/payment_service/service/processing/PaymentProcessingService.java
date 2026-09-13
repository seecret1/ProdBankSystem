package com.github.seecret1.payment_service.service.processing;

import com.github.seecret1.payment_service.dto.message.TransactionMessage;

import java.util.List;

public interface PaymentProcessingService {

    void processMessages(List<TransactionMessage> messages);
}
