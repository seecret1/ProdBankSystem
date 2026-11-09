package com.github.seecret1.invoice_service.exception.non_retryable;

import com.github.seecret1.invoice_service.exception.NonRetryableException;

public class OperationNotFoundException extends NonRetryableException {
    public OperationNotFoundException(String message) {
        super(message);
    }
}
