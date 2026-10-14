package com.github.seecret1.order_service.dto.invoice;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderInvoiceResponse {

    String invoiceId;

    Instant createdAt;
}
