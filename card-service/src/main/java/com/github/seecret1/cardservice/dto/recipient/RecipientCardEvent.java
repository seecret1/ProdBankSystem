package com.github.seecret1.cardservice.dto.recipient;

import java.time.Instant;
import java.time.LocalDate;

public record RecipientCardEvent(

        String eventId,

        String cardId,

        String cardLookupKey,

        String invoiceId,

        boolean active,

        LocalDate dateExpiry,

        long version,

        Instant occurredAt

) { }
