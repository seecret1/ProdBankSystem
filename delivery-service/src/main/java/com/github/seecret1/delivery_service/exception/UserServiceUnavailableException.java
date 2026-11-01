package com.github.seecret1.delivery_service.exception;

public class UserServiceUnavailableException extends RuntimeException {

    public UserServiceUnavailableException(Throwable cause) {
        super("User profile verification is temporarily unavailable", cause);
    }
}
