package com.github.seecret1.invoice_service.exception.non_retryable;

import com.github.seecret1.invoice_service.exception.NonRetryableException;

public class InvoiceAlreadyDeletedException extends NonRetryableException {

    public InvoiceAlreadyDeletedException(String message) {
        super(message);
    }
}
