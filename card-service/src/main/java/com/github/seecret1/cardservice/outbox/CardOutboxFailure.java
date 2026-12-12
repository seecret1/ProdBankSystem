package com.github.seecret1.cardservice.outbox;

record CardOutboxFailure(

        String id,

        String errorMessage

) {
}
