package com.github.seecret1.invoice_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.repository.InboxJdbcRepository;
import com.github.seecret1.invoice_service.service.InboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static com.github.seecret1.invoice_service.utils.Constants.TRANSACTION_CONSUMER;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class InboxServiceImpl implements InboxService {

    private final InboxJdbcRepository inboxRepository;

    private final ObjectMapper objectMapper;

    @Override
    public boolean tryRegister(TransactionMessage message) {
        String eventId = requireEventId(message);
        TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
        String transactionId = requireValue(transaction.id(), "Transaction id must be set");
        String paymentId = requireValue(transaction.paymentId(), "Payment id must be set");

        boolean registered = inboxRepository.tryRegister(
                TRANSACTION_CONSUMER,
                eventId,
                transactionId,
                paymentId
        );

        if (!registered) {
            log.info("Duplicate invoice transaction ignored: eventId={}, transactionId={}, paymentId={}",
                    eventId, transactionId, paymentId);
        }
        return registered;
    }

    private static String requireEventId(TransactionMessage message) {
        if (message == null || message.getTraceId() == null || message.getTraceId().isBlank()) {
            throw new IllegalArgumentException("Transaction event id must be set");
        }
        return message.getTraceId();
    }

    private static String requireValue(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
