package com.github.seecret1.transaction_service.service;

import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.enums.OutboxMessageType;

import java.util.List;

public interface OutboxService {

    void saveOutbox(List<Transaction> transaction, List<TransactionDto> payload, OutboxMessageType messageType);
}
