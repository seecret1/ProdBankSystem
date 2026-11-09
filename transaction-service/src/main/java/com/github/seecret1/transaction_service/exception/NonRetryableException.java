package com.github.seecret1.transaction_service.exception;

public abstract class NonRetryableException extends RuntimeException {

    protected NonRetryableException(String message) {
        super(message);
    }

    protected NonRetryableException(String message, Throwable cause) {
        super(message, cause);
    }
}
