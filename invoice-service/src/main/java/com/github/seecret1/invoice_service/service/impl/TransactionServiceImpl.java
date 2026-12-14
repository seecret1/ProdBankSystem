package com.github.seecret1.invoice_service.service.impl;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.enums.PaymentStatus;
import com.github.seecret1.invoice_service.service.TransactionService;
import com.github.seecret1.invoice_service.service.payment.TransactionOperationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final Map<String, TransactionOperationService> operations;

    @Override
    @CacheEvict(value = {
            "invoiceView", "invoiceHistory", "cardInvoiceById", "cardInvoiceAll"
    }, allEntries = true)
    public TransactionMessage transactionProcessing(
            TransactionMessage message
    ) {
        if (message == null) {
            throw new IllegalArgumentException("Transaction message cannot be null");
        }

        var paymentType = message.getPaymentType();
        log.info("Processing transaction: {}, paymentType: {}", message.getTraceId(), paymentType);

        if (paymentType == null) {
            message.setStatus(PaymentStatus.REJECTED);
            log.warn("Transaction {} rejected: PaymentType is null", message.getTraceId());
            return message;
        }

        TransactionOperationService operation = operations.get(paymentType.name());

        if (operation == null) {
            message.setStatus(PaymentStatus.REJECTED);
            log.warn("Transaction {} rejected: PaymentType {} is not implemented", message.getTraceId(), paymentType);
            return message;
        }

        return operation.process(message);
    }
}
