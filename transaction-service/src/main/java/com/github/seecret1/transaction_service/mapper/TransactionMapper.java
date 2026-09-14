package com.github.seecret1.transaction_service.mapper;

import com.github.seecret1.transaction_service.dto.message.TransactionMessage;
import com.github.seecret1.transaction_service.dto.transaction.TransactionDto;
import com.github.seecret1.transaction_service.entity.Transaction;
import com.github.seecret1.transaction_service.entity.enums.TransactionStatus;
import com.github.seecret1.transaction_service.entity.enums.PaymentStatus;
import com.github.seecret1.transaction_service.entity.enums.PaymentType;
import com.github.seecret1.transaction_service.utils.DetermineTransactionType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class TransactionMapper {

    public Transaction toEntity(TransactionMessage message, String paymentId) {
        return Transaction.builder()
                .id(UUID.randomUUID().toString())
                .paymentId(paymentId)
                .userId(message.getUserId())
                .createdAt(Instant.now())
                .paymentType(message.getPaymentType())
                .paymentStatus(message.getStatus())
                .status(TransactionStatus.PENDING)
                .transactionType(DetermineTransactionType.getTransactionType(message.getPaymentType()))
                .sourceInvoiceId(message.getSourceInvoiceId())
                .destinationInvoiceId(message.getDestinationInvoiceId())
                .amount(message.getAmount())
                .currency(message.getCurrency())
                .build();
    }

    public Transaction fromResponse(
            TransactionDto dto,
            TransactionStatus transactionStatus,
            PaymentType paymentType,
            PaymentStatus paymentStatus
    ) {
        return Transaction.builder()
                .id(dto.id())
                .userId(dto.userId())
                .paymentId(dto.paymentId())
                .sourceInvoiceId(dto.sourceInvoiceId())
                .destinationInvoiceId(dto.destinationInvoiceId())
                .amount(dto.amount())
                .currency(dto.currency())
                .transactionType(dto.transactionType())
                .status(transactionStatus)
                .paymentType(paymentType)
                .paymentStatus(paymentStatus)
                .build();
    }

    public TransactionDto toDto(Transaction entity) {
        return new TransactionDto(
                entity.getId(),
                entity.getUserId(),
                entity.getPaymentId(),
                entity.getSourceInvoiceId(),
                entity.getDestinationInvoiceId(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getTransactionType(),
                entity.getStatus()
        );
    }
}
