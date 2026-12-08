package com.github.seecret1.userservice.outbox;

record PersonOutboxFailure(

        String id,

        String errorMessage

) { }
