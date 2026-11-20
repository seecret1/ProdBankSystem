package com.github.seecet1.outbox_service.dto;

public record OutboxRetry(

        String outboxId,

        String errorMessage

) { }
