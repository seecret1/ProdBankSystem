package com.github.seecret1.invoice_service.exception.non_retryable;

import com.github.seecret1.invoice_service.exception.NonRetryableException;

public class InvoiceAlreadyExistsException extends NonRetryableException {

    public InvoiceAlreadyExistsException(String message) {
        super(message);
    }
}
