package com.github.seecret1.transaction_service.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.dto.payment.PaymentResponse;
import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.enums.OutboxMessageType;
import com.github.seecret1.transaction_service.exception.InvalidTransactionMessageException;
import com.github.seecret1.transaction_service.mapper.TransactionMapper;
import com.github.seecret1.transaction_service.repository.TransactionJdbcRepository;
import com.github.seecret1.transaction_service.service.InboxService;
import com.github.seecret1.transaction_service.service.OutboxService;
import com.github.seecret1.transaction_service.service.TransactionService;
import com.github.seecret1.transaction_service.utils.DetermineTransactionStatus;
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
public class TransactionServiceImpl implements TransactionService {

    private final OutboxService outboxService;

    private final TransactionJdbcRepository transactionJdbcRepository;

    private final InboxService inboxService;

    private final TransactionMapper transactionMapper;

    private final ObjectMapper objectMapper;

    @Override
    public void processRequest(List<TransactionMessage> messages) {
        log(messages);
        List<Transaction> transactions = new ArrayList<>(messages.size());
        List<TransactionDto> dtoList = new ArrayList<>(messages.size());

        for (var message : messages) {
            PaymentResponse payment = convertData(message, PaymentResponse.class);

            boolean newEvent = inboxService.tryRegisterRequest(message, payment.id());

            if (!newEvent) continue;

            var entity = transactionMapper.toEntity(message, payment.id());
            transactions.add(entity);
            dtoList.add(transactionMapper.toDto(entity));
        }
        if (transactions.isEmpty()) return;
        transactionJdbcRepository.saveBatch(transactions);
        outboxService.saveOutbox(transactions, dtoList, OutboxMessageType.TRANSACTION_REQUEST);
    }

    @Override
    public void processResponse(List<TransactionMessage> messages) {
        log(messages);
        List<Transaction> transactions = new ArrayList<>(messages.size());
        List<TransactionDto> transactionsDto = new ArrayList<>(messages.size());

        for (var message : messages) {
            log.debug("Processing response message: {}", message);
            TransactionDto dto = convertData(message, TransactionDto.class);

            boolean newEvent = inboxService.tryRegisterResponse(message, dto.paymentId());

            if (!newEvent) continue;

            var transaction = transactionMapper.fromResponse(
                    dto,
                    DetermineTransactionStatus.getTransactionStatus(message.getStatus()),
                    message.getPaymentType(),
                    message.getStatus()
            );
            transactions.add(transaction);
            transactionsDto.add(transactionMapper.toDto(transaction));
        }
        if (transactions.isEmpty()) return;
        transactionJdbcRepository.updateBatch(transactions);
        outboxService.saveOutbox(transactions, transactionsDto, OutboxMessageType.TRANSACTION_RESPONSE);
    }

    private static void log(List<TransactionMessage> messages) {
        log.info("Processing messages: {}", messages.size());
    }

    private <T> T convertData(TransactionMessage message, Class<T> targetType) {
        if (message == null) {
            throw new InvalidTransactionMessageException("Transaction message must be set");
        }
        T value = objectMapper.convertValue(message.getData(), targetType);
        if (value == null) {
            throw new InvalidTransactionMessageException(
                    "Transaction payload must be set: traceId=" + message.getTraceId()
            );
        }
        return value;
    }
}
