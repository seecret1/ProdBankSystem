package com.github.seecret1.invoice_service.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.entity.InvoiceOutbox;
import com.github.seecret1.invoice_service.repository.OutboxJdbcRepository;
import com.github.seecret1.invoice_service.service.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class OutboxServiceImpl implements OutboxService {

    private final OutboxJdbcRepository repository;

    private final ObjectMapper objectMapper;

    @Override
    public void saveBatch(List<TransactionMessage> messages) {
        List<InvoiceOutbox> outboxes = new ArrayList<>(messages.size());
        for (TransactionMessage message : messages) {
            TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
            try {
                outboxes.add(buildInvoiceOutbox(message, transaction));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Could not serialize invoice outbox payload", e);
            }
        }
        repository.saveBatch(outboxes);
    }

    @Override
    public void save(TransactionMessage message) {
        TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
        try {
            repository.save(buildInvoiceOutbox(message, transaction));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize invoice outbox payload", e);
        }
    }

    private InvoiceOutbox buildInvoiceOutbox(TransactionMessage message, TransactionDto transaction) throws JsonProcessingException {
        return InvoiceOutbox.builder()
                .id(UUID.randomUUID().toString())
                .userId(message.getUserId())
                .paymentId(transaction.paymentId())
                .invoiceId(message.getSourceInvoiceId())
                .sourceInvoiceId(message.getSourceInvoiceId())
                .destinationInvoiceId(message.getDestinationInvoiceId())
                .amount(message.getAmount())
                .currency(message.getCurrency())
                .status(message.getStatus())
                .payload(objectMapper.writeValueAsString(message))
                .createdAt(Instant.now())
                .retryCount(0)
                .build();
    }
}
