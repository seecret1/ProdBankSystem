package com.github.seecret1.delivery_service.exception;

public class InvalidCourierCandidateException extends DeliveryException {

    public InvalidCourierCandidateException(String userId) {
        super("User %s must have an active confirmed profile to become a courier", userId);
    }
}
