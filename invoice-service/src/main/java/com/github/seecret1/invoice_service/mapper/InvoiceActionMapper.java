package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.entity.InvoiceAction;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class InvoiceActionMapper {

    public InvoiceAction toAction(
            String id,
            String userId,
            String action,
            InvoiceStatus previousStatus
    ) {
        return InvoiceAction.builder()
                .invoiceId(id)
                .userId(userId)
                .action(action)
                .previousStatus(previousStatus.name())
                .createdAt(Instant.now())
                .build();
    }
}
