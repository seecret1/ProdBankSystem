package com.github.seecet1.outbox_service.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecet1.outbox_service.dto.message.TransactionMessage;
import com.github.seecet1.outbox_service.entity.InvoiceOutbox;
import com.github.seecet1.outbox_service.entity.PaymentOutbox;
import com.github.seecet1.outbox_service.entity.TransactionOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ManualMapper {

    private final ObjectMapper objectMapper;

    public TransactionMessage toTransactionMessage(
            PaymentOutbox payment
    ) {
        return TransactionMessage.builder()
                .traceId(payment.getId())
                .userId(payment.getUserId())
                .sourceInvoiceId(payment.getSourceInvoiceId())
                .destinationInvoiceId(payment.getDestinationInvoiceId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .paymentType(payment.getEventType())
                .status(payment.getStatus())
                .data(readPayload(payment.getPayload()))
                .timestamp(Instant.now())
                .build();
    }

    public TransactionMessage toTransactionMessage(TransactionOutbox transaction) {
        return TransactionMessage.builder()
                .traceId(transaction.getId())
                .userId(transaction.getUserId())
                .sourceInvoiceId(transaction.getSourceInvoiceId())
                .destinationInvoiceId(transaction.getDestinationInvoiceId())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .paymentType(transaction.getPaymentType())
                .status(transaction.getPaymentStatus())
                .data(readPayload(transaction.getPayload()))
                .timestamp(Instant.now())
                .build();
    }

    public TransactionMessage toTransactionMessage(InvoiceOutbox invoice) {
        try {
            return objectMapper.readValue(invoice.getPayload(), TransactionMessage.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not deserialize invoice outbox payload", e);
        }
    }

    private Object readPayload(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not deserialize outbox payload", e);
        }
    }
}
