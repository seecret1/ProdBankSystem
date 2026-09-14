package com.github.seecret1.transaction_service.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.TransactionOutbox;
import com.github.seecret1.transaction_service.entity.enums.OutboxMessageType;
import com.github.seecret1.transaction_service.repository.OutboxJdbcRepository;
import com.github.seecret1.transaction_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.REPEATABLE_READ, propagation = Propagation.MANDATORY)
public class OutboxServiceImpl implements OutboxService {

    private final OutboxJdbcRepository outboxJdbcRepository;

    private final ObjectMapper objectMapper;

    @Override
    public void saveOutbox(
            List<Transaction> transaction,
            List<TransactionDto> payload,
            OutboxMessageType messageType
    ) {
        try {
            List<TransactionOutbox> outboxList = new ArrayList<>(transaction.size());
            for (int i = 0; i < transaction.size(); i++) {
                var outbox = TransactionOutbox.builder()
                        .id(UUID.randomUUID().toString())
                        .userId(transaction.get(i).getUserId())
                        .paymentId(transaction.get(i).getPaymentId())
                        .sourceInvoiceId(transaction.get(i).getSourceInvoiceId())
                        .destinationInvoiceId(transaction.get(i).getDestinationInvoiceId())
                        .amount(transaction.get(i).getAmount())
                        .currency(transaction.get(i).getCurrency())
                        .payload(objectMapper.writeValueAsString(payload.get(i)))
                        .createdAt(transaction.get(i).getCreatedAt())
                        .transactionId(transaction.get(i).getId())
                        .status(transaction.get(i).getStatus())
                        .eventType(transaction.get(i).getTransactionType())
                        .messageType(messageType)
                        .paymentType(transaction.get(i).getPaymentType())
                        .paymentStatus(transaction.get(i).getPaymentStatus())
                        .retryCount(0)
                        .build();

                outboxList.add(outbox);
            }
            outboxJdbcRepository.saveBatch(outboxList);

        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
