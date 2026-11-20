package com.github.seecret1.payment_service.dto.recipient;

import java.time.Instant;

public record RecipientUserEvent(

        String eventId,

        String userId,

        String phoneLookupKey,

        boolean active,

        long version,

        Instant occurredAt

) { }
