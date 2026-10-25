package com.github.seecret1.invoice_service.service.payment.operation;

import com.github.seecret1.invoice_service.dto.DebitPlan;
import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.OperationType;

import java.math.BigDecimal;

public interface InvoiceOperation {

    DebitPlan prepareDebit(Invoice invoice, BigDecimal amount, OperationType operationType);

    void validateCredit(Invoice invoice);

    void debit(Invoice invoice, DebitPlan plan, OperationType operationType);

    void credit(Invoice invoice, BigDecimal amount);
}
