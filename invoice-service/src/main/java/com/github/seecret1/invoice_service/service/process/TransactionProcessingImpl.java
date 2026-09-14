package com.github.seecret1.invoice_service.service.process;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.service.InvoiceOutboxService;
import com.github.seecret1.invoice_service.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TransactionProcessingImpl implements TransactionProcessing {

    private final TransactionService transactionService;

    private final InvoiceOutboxService outboxService;

    @Override
    public void transactionProcessing(List<TransactionMessage> messages) {
        List<TransactionMessage> responses = messages.stream()
                .map(transactionService::transactionProcessing)
                .toList();
        outboxService.saveBatch(responses);
    }
}
