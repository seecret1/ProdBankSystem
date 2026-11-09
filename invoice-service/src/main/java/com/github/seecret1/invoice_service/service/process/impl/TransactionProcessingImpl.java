package com.github.seecret1.invoice_service.service.process.impl;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.exception.NonRetryableException;
import com.github.seecret1.invoice_service.service.InboxService;
import com.github.seecret1.invoice_service.service.OutboxService;
import com.github.seecret1.invoice_service.service.TransactionService;
import com.github.seecret1.invoice_service.service.process.TransactionProcessing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class TransactionProcessingImpl implements TransactionProcessing {

    private final TransactionService transactionService;

    private final InboxService inboxService;

    private final OutboxService outboxService;

    @Override
    public void transactionProcessing(List<TransactionMessage> messages) {
        List<TransactionMessage> responses = new ArrayList<>(messages.size());
        for (TransactionMessage message : messages) {
            if (!inboxService.tryRegister(message)) {
                continue;
            }
            responses.add(processMessage(message));
        }
        if (!responses.isEmpty()) {
            outboxService.saveBatch(responses);
        }
    }

    private TransactionMessage processMessage(TransactionMessage message) {
        try {
            return transactionService.transactionProcessing(message);

        } catch (NonRetryableException exception) {
            log.warn("Transaction rejected: traceId={}, type={}, message={}",
                    message.getTraceId(), exception.getClass().getSimpleName(), exception.getMessage());

            message.setStatus(PaymentStatus.REJECTED);
            return message;
        }
    }
}
