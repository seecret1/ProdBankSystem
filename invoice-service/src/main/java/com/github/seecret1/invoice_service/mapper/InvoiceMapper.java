package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.response.CardCreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.CardInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    public List<InvoiceResponse> toDebitInvoiceResponseList(List<CardInvoiceResponse> cardInvoiceResponses) {
        return cardInvoiceResponses.stream().map(this::toDebitInvoiceResponse).toList();
    }

    public InvoiceResponse toDebitInvoiceResponse(CardInvoiceResponse response) {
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

    public List<InvoiceResponse> toCreditInvoiceResponseList(List<CardCreditInvoiceResponse> cardInvoiceResponses) {
        return cardInvoiceResponses.stream().map(this::toCreditInvoiceResponse).toList();
    }

    public InvoiceResponse toCreditInvoiceResponse(CardCreditInvoiceResponse response) {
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
