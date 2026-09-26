package com.github.seecret1.cardservice.exception;

public class LimitException extends RuntimeException {
    public LimitException(String message) {
        super(message);
    }
}
