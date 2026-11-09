package com.github.seecret1.invoice_service.exception;

public abstract class RetryableException extends RuntimeException {

    protected RetryableException(String message) {
        super(message);
    }

    protected RetryableException(String message, Throwable cause) {
        super(message, cause);
    }
}
