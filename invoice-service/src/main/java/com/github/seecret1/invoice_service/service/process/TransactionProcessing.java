package com.github.seecret1.invoice_service.service.process;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;

import java.util.List;

public interface TransactionProcessing {

    void transactionProcessing(List<TransactionMessage> messages);
}
