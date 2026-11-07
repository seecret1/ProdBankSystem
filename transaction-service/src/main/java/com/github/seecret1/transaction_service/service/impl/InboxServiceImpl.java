package com.github.seecret1.transaction_service.service.impl;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.exception.InvalidTransactionMessageException;
import com.github.seecret1.transaction_service.repository.InboxJdbcRepository;
import com.github.seecret1.transaction_service.service.InboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static com.github.seecret1.transaction_service.utils.Constant.REQUEST_CONSUMER;
import static com.github.seecret1.transaction_service.utils.Constant.RESPONSE_CONSUMER;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class InboxServiceImpl implements InboxService {

    private final InboxJdbcRepository inboxRepository;

    @Override
    public boolean tryRegisterRequest(TransactionMessage message, String paymentId) {
        return tryRegister(REQUEST_CONSUMER, message, paymentId);
    }

    @Override
    public boolean tryRegisterResponse(TransactionMessage message, String paymentId) {
        return tryRegister(RESPONSE_CONSUMER, message, paymentId);
    }

    private boolean tryRegister(
            String consumerName,
            TransactionMessage message,
            String paymentId
    ) {
        String eventId = requireEventId(message);
        requirePaymentId(paymentId);

        boolean registered = inboxRepository.tryRegister(
                consumerName,
                eventId,
                paymentId
        );

        if (!registered) {
            log.info("Duplicate transaction event ignored: consumer={}, eventId={}, paymentId={}",
                    consumerName, eventId, paymentId);
        }
        return registered;
    }

    private static String requireEventId(TransactionMessage message) {
        if (message == null || message.getTraceId() == null || message.getTraceId().isBlank()) {
            throw new InvalidTransactionMessageException("Transaction event id must be set");
        }
        return message.getTraceId();
    }

    private static void requirePaymentId(String paymentId) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new InvalidTransactionMessageException("Payment id must be set");
        }
    }
}
