package com.github.seecret1.delivery_service.exception;

public class ActiveDeliveryExistsException extends DeliveryException {

    public ActiveDeliveryExistsException(String message, Object... args) {
        super(message, args);
    }
}
