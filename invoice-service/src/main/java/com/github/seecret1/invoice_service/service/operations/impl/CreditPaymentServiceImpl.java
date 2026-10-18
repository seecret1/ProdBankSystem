package com.github.seecret1.invoice_service.service.operations.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.invoice_service.dto.message.TransactionMessage;
import com.github.seecret1.invoice_service.repository.InvoiceRepository;
import com.github.seecret1.invoice_service.repository.OperationRepository;
import com.github.seecret1.invoice_service.service.InvoiceEntityService;
import com.github.seecret1.invoice_service.service.operations.TransactionOperationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service("CREDIT_PAYMENT")
@RequiredArgsConstructor
public class CreditPaymentServiceImpl implements TransactionOperationService {

    private final InvoiceEntityService invoiceEntityService;

    private final InvoiceRepository invoiceRepository;

    private final OperationRepository operationRepository;

    private final ObjectMapper objectMapper;

    @Override
    public TransactionMessage process(TransactionMessage message) {
        return null;
    }
}
