package com.github.seecret1.cardservice.outbox;

record CardOutboxEvent(

        String id,

        String aggregateKey,

        String topic,

        String payload

) {
}
