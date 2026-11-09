package com.github.seecret1.invoice_service.exception.non_retryable;

import com.github.seecret1.invoice_service.exception.NonRetryableException;

public class InvoiceNotFoundException extends NonRetryableException {

    public InvoiceNotFoundException(String message) {
        super(message);
    }
}
