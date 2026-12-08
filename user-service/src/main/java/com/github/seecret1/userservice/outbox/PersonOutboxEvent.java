package com.github.seecret1.userservice.outbox;

record PersonOutboxEvent(
        String id,
        String aggregateKey,
        String topic,
        String payload
) {
}
