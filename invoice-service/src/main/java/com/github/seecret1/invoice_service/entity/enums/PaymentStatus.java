package com.github.seecret1.invoice_service.entity.enums;

public enum PaymentStatus {

    CREATED,

    AWAITING_CONFIRMATION,

    CONFIRMED,

    REJECTED,

    PROCESSING,

    COMPLETED,

    FAILED,

    CANCELLED
}
