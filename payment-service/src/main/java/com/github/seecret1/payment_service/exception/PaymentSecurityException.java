package com.github.seecret1.payment_service.exception;

public class PaymentSecurityException extends RuntimeException {
    public PaymentSecurityException(String message) {
        super(message);
    }
}
