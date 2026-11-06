package com.github.seecret1.invoice_service.service.payment.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.Operation;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.OperationDirection;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import com.github.seecret1.invoice_service.service.payment.TransactionOperationService;
import com.github.seecret1.invoice_service.utils.OperationTypeHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service("REFUND")
@RequiredArgsConstructor
public class RefundServiceImpl implements TransactionOperationService {

    private final InvoiceRepository invoiceRepository;

    private final OperationRepository operationRepository;

    private final ObjectMapper objectMapper;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionMessage process(TransactionMessage message) {
        try {
            log.info("Processing refund: {}", message.getTraceId());
            message.setStatus(PaymentStatus.PROCESSING);

            Invoice source = findForUpdate(message.getSourceInvoiceId(), "Source");
            Invoice destination = findForUpdate(message.getDestinationInvoiceId(), "Destination");

            if (!(source instanceof CardInvoice sourceInvoice)) {
                throw rejection(message, "Source invoice must be a card invoice");
            }
            if (!(destination instanceof CardInvoice destinationInvoice)) {
                throw rejection(message, "Destination invoice must be a card invoice");
            }

            validate(sourceInvoice, destinationInvoice, message);

            TransactionDto transaction = objectMapper.convertValue(message.getData(), TransactionDto.class);
            OperationType operationType = OperationTypeHelper.determineOperationType(
                    transaction.transactionType(), message.getPaymentType()
            );
            BigDecimal amount = message.getAmount();

            String transactionId = transaction.id() != null ? transaction.id() : message.getTraceId();
            Operation sourceOperation = createOperation(
                    amount, operationType, OperationDirection.EXPENSE,
                    transactionId, sourceInvoice.getId()
            );
            Operation destinationOperation = createOperation(
                    amount, operationType, OperationDirection.INCOME,
                    transactionId, destinationInvoice.getId()
            );
            operationRepository.saveAll(List.of(sourceOperation, destinationOperation));

            sourceInvoice.setBalance(sourceInvoice.getBalance().subtract(amount));
            destinationInvoice.setBalance(destinationInvoice.getBalance().add(amount));
            sourceInvoice.setOperation(sourceOperation);
            destinationInvoice.setOperation(destinationOperation);
            invoiceRepository.saveAll(List.of(sourceInvoice, destinationInvoice));

            log.info("Refund successfully processed: {}", message.getTraceId());
            return message;
        } catch (IllegalArgumentException ex) {
            log.warn("Refund {} rejected: {}", message.getTraceId(), ex.getMessage());
            message.setStatus(PaymentStatus.REJECTED);
            return message;
        } catch (Exception ex) {
            log.error("Failed to process refund: {}", message.getTraceId(), ex);
            message.setStatus(PaymentStatus.FAILED);
            return message;
        }
    }

    private Invoice findForUpdate(String invoiceId, String role) {
        if (invoiceId == null || invoiceId.isBlank()) {
            throw new IllegalArgumentException(role + " invoice id must be set");
        }
        return invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException(role + " invoice not found: " + invoiceId));
    }

    private void validate(
            CardInvoice sourceInvoice,
            CardInvoice destinationInvoice,
            TransactionMessage message
    ) {
        BigDecimal amount = message.getAmount();
        if (amount == null || amount.signum() <= 0) {
            throw rejection(message, "Refund amount must be greater than zero");
        }
        if (sourceInvoice.getId().equals(destinationInvoice.getId())) {
            throw rejection(message, "Source and destination invoices must be different");
        }
        if (message.getUserId() == null || !message.getUserId().equals(sourceInvoice.getUserId())) {
            throw rejection(message, "Source invoice does not belong to the refund owner");
        }
        if (sourceInvoice.getStatus() != InvoiceStatus.ACTIVE ||
                destinationInvoice.getStatus() != InvoiceStatus.ACTIVE) {
            throw rejection(message, "Both invoices must be active");
        }
        if (!sourceInvoice.getCurrency().equals(message.getCurrency()) ||
                !destinationInvoice.getCurrency().equals(message.getCurrency())) {
            throw rejection(message, "Invoice currencies must match the refund currency");
        }
        if (sourceInvoice.getBalance() == null || sourceInvoice.getBalance().compareTo(amount) < 0) {
            throw rejection(message, "Insufficient balance on source invoice");
        }
        if (destinationInvoice.getBalance() == null) {
            throw rejection(message, "Destination invoice has no balance");
        }
    }

    private Operation createOperation(
            BigDecimal amount,
            OperationType type,
            OperationDirection direction,
            String transactionId,
            String invoiceId
    ) {
        return Operation.builder()
                .amount(amount)
                .fullAmount(amount)
                .commissionAmount(BigDecimal.ZERO)
                .commissionPercent(BigDecimal.ZERO)
                .operationType(type)
                .direction(direction)
                .transactionId(transactionId)
                .invoiceId(invoiceId)
                .build();
    }

    private IllegalArgumentException rejection(TransactionMessage message, String reason) {
        message.setStatus(PaymentStatus.REJECTED);
        return new IllegalArgumentException(reason);
    }
}
