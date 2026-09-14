package com.github.seecet1.outbox_service.dto;

public record KafkaSendResult(

        String outboxId,

        boolean success,

        Throwable error
) {
}