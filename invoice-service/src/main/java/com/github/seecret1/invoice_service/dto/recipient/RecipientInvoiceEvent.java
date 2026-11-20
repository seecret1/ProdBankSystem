package com.github.seecret1.invoice_service.dto.recipient;

import java.time.Instant;

public record RecipientInvoiceEvent(
        String eventId,
        String userId,
        String currency,
        String primaryInvoiceId,
        boolean active,
        long version,
        Instant occurredAt
) {
}
