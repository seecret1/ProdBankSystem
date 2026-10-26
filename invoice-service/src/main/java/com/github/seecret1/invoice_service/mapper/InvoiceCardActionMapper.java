package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.entity.InvoiceCardAction;
import com.github.seecret1.invoice_service.entity.enums.CardActionStatus;
import com.github.seecret1.invoice_service.entity.enums.OrderStatus;
import org.springframework.stereotype.Component;

@Component
public class InvoiceCardActionMapper {

    public InvoiceCardAction toAction(
            OrderInvoiceDto request,
            OrderStatus status,
            String message
    ) {
        return InvoiceCardAction.builder()
                .id(request.getOrderId())
                .invoiceId(request.getInvoiceId())
                .cardId(request.getProductId())
                .userId(request.getUserId())
                .action(request.getAction())
                .dateExpiry(request.getDateExpiry())
                .status(CardActionStatus.valueOf(status.name()))
                .message(message)
                .build();
    }
}
