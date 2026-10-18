package com.github.seecret1.invoice_service.service.operations;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;

public interface TransactionOperationService {

    TransactionMessage process(TransactionMessage message);
}