package com.github.seecret1.invoice_service.service;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;

import java.util.List;

public interface InvoiceOutboxService {

    void saveBatch(List<TransactionMessage> messages);
}
