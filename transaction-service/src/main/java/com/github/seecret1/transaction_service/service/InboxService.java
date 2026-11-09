package com.github.seecret1.transaction_service.service;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;

public interface InboxService {

    boolean tryRegisterRequest(TransactionMessage message, String paymentId);

    boolean tryRegisterResponse(TransactionMessage message, String paymentId);
}
