package com.github.seecret1.invoice_service.service.process.impl;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.service.InboxService;
import com.github.seecret1.invoice_service.service.InvoiceOutboxService;
import com.github.seecret1.invoice_service.service.TransactionService;
import com.github.seecret1.invoice_service.service.process.TransactionProcessing;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TransactionProcessingImpl implements TransactionProcessing {

    private final TransactionService transactionService;

    private final InboxService inboxService;

    private final InvoiceOutboxService outboxService;

    @Override
    public void transactionProcessing(List<TransactionMessage> messages) {
        List<TransactionMessage> responses = new ArrayList<>(messages.size());
        for (TransactionMessage message : messages) {
            if (!inboxService.tryRegister(message)) {
                continue;
            }
            responses.add(transactionService.transactionProcessing(message));
        }
        if (!responses.isEmpty()) {
            outboxService.saveBatch(responses);
        }
    }
}
