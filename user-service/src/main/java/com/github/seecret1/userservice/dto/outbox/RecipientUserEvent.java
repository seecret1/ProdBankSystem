package com.github.seecret1.userservice.dto.outbox;

import java.time.Instant;

public record RecipientUserEvent(

        String eventId,

        String userId,

        String phoneLookupKey,

        boolean active,

        long version,

        Instant occurredAt

) { }
