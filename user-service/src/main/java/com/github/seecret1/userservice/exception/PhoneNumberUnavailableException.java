package com.github.seecret1.userservice.exception;

public class PhoneNumberUnavailableException extends RuntimeException {

    public PhoneNumberUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public PhoneNumberUnavailableException(String message) {
        super(message);
    }
}
