package com.github.seecret1.userservice.outbox;

record RecipientEventsOutboxFailure(

        String id,

        String errorMessage

) { }
