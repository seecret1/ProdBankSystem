package com.github.seecret1.transaction_service.exception;

public class InvalidTransactionMessageException extends NonRetryableException {

    public InvalidTransactionMessageException(String message) {
        super(message);
    }

    public InvalidTransactionMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
