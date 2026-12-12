package com.github.seecret1.userservice.outbox;

record RecipientEvent(
        String id,
        String aggregateKey,
        String topic,
        String payload
) {
}
