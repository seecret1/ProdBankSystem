package com.github.seecret1.invoice_service.service.payment.impl;

import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.entity.enums.OperationType;
import com.github.seecret1.invoice_service.service.payment.TransactionOperationService;
import com.github.seecret1.invoice_service.service.payment.operation.InvoicePaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service("CARD_PAYMENT")
@RequiredArgsConstructor
public class DebitPaymentServiceImpl implements TransactionOperationService {

    private final InvoicePaymentService invoicePaymentService;

    @Override
    public TransactionMessage process(TransactionMessage message) {
        return invoicePaymentService.process(message, OperationType.PAYMENT);
    }
}
