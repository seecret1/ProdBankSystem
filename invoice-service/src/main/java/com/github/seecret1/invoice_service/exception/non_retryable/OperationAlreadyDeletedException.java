package com.github.seecret1.invoice_service.exception.non_retryable;

import com.github.seecret1.invoice_service.exception.NonRetryableException;

public class OperationAlreadyDeletedException extends NonRetryableException {
    public OperationAlreadyDeletedException(String message) {
        super(message);
    }
}
