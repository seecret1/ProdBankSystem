package com.github.seecret1.invoice_service.exception.retryable;

import com.github.seecret1.invoice_service.exception.RetryableException;

public class InvoiceException extends RetryableException {

    public InvoiceException(String message) {
        super(message);
    }
}
