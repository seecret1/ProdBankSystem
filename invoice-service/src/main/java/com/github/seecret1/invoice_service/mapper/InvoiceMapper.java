package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.response.CardInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    public List<InvoiceResponse> toInvoiceResponseList(List<CardInvoiceResponse> cardInvoiceResponses) {
        return cardInvoiceResponses.stream()
                .map(this::toInvoiceResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    public InvoiceResponse toInvoiceResponse(CardInvoiceResponse response) {
        return new InvoiceResponse(
                response.id(),
                response.cardId(),
                response.cardType(),
                response.invoiceNumber(),
                response.currency(),
                response.status(),
                response.balance(),
                response.deleted()
        );
    }
}
