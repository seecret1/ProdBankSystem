package com.github.seecret1.delivery_service.exception;

public class NotActiveCouriers extends RuntimeException {

    public NotActiveCouriers() {
        super("Сервис доставки сейчас испытывает высокую нагрузку: нет свободных курьеров. Пожалуйста, попробуйте позже.");
    }

    public NotActiveCouriers(String message) {
        super(message);
    }
}
