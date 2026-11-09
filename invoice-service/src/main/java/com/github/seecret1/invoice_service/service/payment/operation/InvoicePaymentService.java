package com.github.seecret1.invoice_service.service.payment.operation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.dto.transaction.TransactionDto;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.Operation;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import com.github.seecret1.invoice_service.entity.enums.OperationDirection;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
@Slf4j
@RequiredArgsConstructor
public class InvoicePaymentService {

    private final InvoiceRepository invoiceRepository;

    private final OperationRepository operationRepository;

    private final InvoiceOperationRegistry invoiceOperationRegistry;

    private final ObjectMapper objectMapper;

    @Transactional
    public TransactionMessage process(
            TransactionMessage message,
            OperationType operationType
    ) {
        try {
            return processTransaction(message, operationType);
        } catch (IllegalArgumentException ex) {
            log.warn("Transaction {} rejected: {}", message.getTraceId(), ex.getMessage());
            message.setStatus(PaymentStatus.REJECTED);
            return message;
        }
    }

    private TransactionMessage processTransaction(
            TransactionMessage message,
            OperationType operationType
    ) {
        validateMessage(message);

        var sourceInvoiceId = message.getSourceInvoiceId();
        var destinationInvoiceId = message.getDestinationInvoiceId();
        var transaction = message.getData() == null
                ? null
                : objectMapper.convertValue(message.getData(), TransactionDto.class);
        var transactionId = transaction != null && transaction.id() != null
                ? transaction.id()
                : message.getTraceId();
        var invoices = findInvoicesForUpdate(sourceInvoiceId, destinationInvoiceId);
        var sourceInvoice = sourceInvoiceId.equals(invoices.get(0).getId())
                ? invoices.get(0)
                : invoices.get(1);
        var destinationInvoice = destinationInvoiceId.equals(invoices.get(0).getId())
                ? invoices.get(0)
                : invoices.get(1);

        validateInvoices(sourceInvoice, destinationInvoice, message, operationType);

        var sourceOperation = invoiceOperationRegistry.getOperation(sourceInvoice);
        var destinationOperation = invoiceOperationRegistry.getOperation(destinationInvoice);
        var debitPlan = sourceOperation.prepareDebit(
                sourceInvoice,
                message.getAmount(),
                operationType
        );
        destinationOperation.validateCredit(destinationInvoice);

        var sourceInvoiceOperation = createOperation(
                operationType,
                debitPlan.amount(),
                debitPlan.total(),
                debitPlan.commission(),
                debitPlan.percent(),
                OperationDirection.EXPENSE,
                transactionId,
                sourceInvoiceId
        );
        var destinationInvoiceOperation = createOperation(
                operationType,
                debitPlan.amount(),
                debitPlan.amount(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                OperationDirection.INCOME,
                transactionId,
                destinationInvoiceId
        );

        sourceOperation.debit(sourceInvoice, debitPlan, operationType);
        destinationOperation.credit(destinationInvoice, debitPlan.amount());

        operationRepository.saveAll(List.of(sourceInvoiceOperation, destinationInvoiceOperation));
        sourceInvoice.setOperation(sourceInvoiceOperation);
        destinationInvoice.setOperation(destinationInvoiceOperation);
        invoiceRepository.saveAll(List.of(sourceInvoice, destinationInvoice));

        message.setStatus(PaymentStatus.PROCESSING);
        log.info(
                "Transaction {} prepared: sourceType={}, destinationType={}",
                message.getTraceId(),
                sourceInvoice.getInvoiceType(),
                destinationInvoice.getInvoiceType()
        );
        return message;
    }

    private void validateMessage(TransactionMessage message) {
        var sourceInvoiceId = message.getSourceInvoiceId();
        var destinationInvoiceId = message.getDestinationInvoiceId();
        var amount = message.getAmount();

        if (sourceInvoiceId == null ||
                sourceInvoiceId.isBlank() ||
                destinationInvoiceId == null ||
                destinationInvoiceId.isBlank() ||
                sourceInvoiceId.equals(destinationInvoiceId)) {
            throw new IllegalArgumentException("Two different invoice ids are required");
        }
        if (amount == null ||
                amount.signum() <= 0 ||
                amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException(
                    "Amount must be positive with at most two decimal places"
            );
        }
    }

    private List<Invoice> findInvoicesForUpdate(
            String sourceInvoiceId,
            String destinationInvoiceId
    ) {
        var sourceFirst = sourceInvoiceId.compareTo(destinationInvoiceId) < 0;
        var firstInvoiceId = sourceFirst ? sourceInvoiceId : destinationInvoiceId;
        var secondInvoiceId = sourceFirst ? destinationInvoiceId : sourceInvoiceId;

        return List.of(
                findForUpdate(firstInvoiceId),
                findForUpdate(secondInvoiceId)
        );
    }

    private void validateInvoices(
            Invoice sourceInvoice,
            Invoice destinationInvoice,
            TransactionMessage message,
            OperationType operationType
    ) {
        Invoice ownedInvoice = operationType == OperationType.DEPOSIT
                ? destinationInvoice
                : sourceInvoice;
        if (message.getUserId() == null ||
                !message.getUserId().equals(ownedInvoice.getUserId())) {
            throw new IllegalArgumentException(
                    "Card invoice does not belong to payment owner"
            );
        }

        validateInvoice(sourceInvoice, message);
        validateInvoice(destinationInvoice, message);
    }

    private void validateInvoice(Invoice invoice, TransactionMessage message) {
        if (!Boolean.FALSE.equals(invoice.getDeleted()) ||
                invoice.getStatus() != InvoiceStatus.ACTIVE) {
            throw new IllegalArgumentException("Both invoices must be active and not deleted");
        }
        if (message.getCurrency() == null ||
                !Objects.equals(invoice.getCurrency(), message.getCurrency())) {
            throw new IllegalArgumentException(
                    "Invoice currencies must match payment currency"
            );
        }
    }

    private Operation createOperation(
            OperationType operationType,
            BigDecimal amount,
            BigDecimal fullAmount,
            BigDecimal commissionAmount,
            BigDecimal commissionPercent,
            OperationDirection direction,
            String transactionId,
            String invoiceId
    ) {
        return Operation.builder()
                .operationType(operationType)
                .direction(direction)
                .amount(amount)
                .fullAmount(fullAmount)
                .commissionAmount(commissionAmount)
                .commissionPercent(commissionPercent)
                .transactionId(transactionId)
                .invoiceId(invoiceId)
                .build();
    }

    private Invoice findForUpdate(String invoiceId) {
        return invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invoice not found: " + invoiceId
                ));
    }
}
