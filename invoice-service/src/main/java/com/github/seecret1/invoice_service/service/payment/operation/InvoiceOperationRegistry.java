package com.github.seecret1.invoice_service.service.payment.operation;

import com.github.seecret1.invoice_service.entity.Invoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class InvoiceOperationRegistry {

    private final Map<InvoiceType, InvoiceOperation> operations;

    public InvoiceOperationRegistry(
            DebitInvoiceOperation debitInvoiceOperation,
            CreditInvoiceOperation creditInvoiceOperation
    ) {
        operations = Map.of(
                InvoiceType.DEBIT, debitInvoiceOperation,
                InvoiceType.DEBIT_PERSONAL, debitInvoiceOperation,
                InvoiceType.CREDIT, creditInvoiceOperation
        );
    }

    public InvoiceOperation getOperation(Invoice invoice) {
        var invoiceType = invoice.getInvoiceType();
        var operation = invoiceType == null ? null : operations.get(invoiceType);

        if (operation == null) {
            throw new IllegalArgumentException("Unsupported invoice type: " + invoiceType);
        }

        return operation;
    }
}
