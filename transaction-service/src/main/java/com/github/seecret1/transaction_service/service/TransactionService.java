package com.github.seecret1.transaction_service.service;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;

import java.util.List;

public interface TransactionService {

    void processRequest(List<TransactionMessage> message);

    void processResponse(List<TransactionMessage> message);
}
