package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.request.CardCreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CardCreditInvoiceResponse;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.enums.CardType;
import com.github.seecret1.invoice_service.entity.enums.CreditInvoiceType;
import com.github.seecret1.invoice_service.entity.enums.InvoiceStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CreditInvoiceMapper {

    public CreditInvoice toEntity(CardCreditInvoiceCreateRequest request) {
        return CreditInvoice.builder()
                .cardId(request.cardId())
                .creditId(request.creditId())
                .creditInvoiceType(CreditInvoiceType.CARD)
                .userId(request.userId())
                .invoiceNumber(request.invoiceNumber())
                .currency(request.currency())
                .status(InvoiceStatus.ACTIVE)
                .balance(BigDecimal.ZERO)
                .creditLimit(request.creditLimit())
                .availableCredit(request.creditLimit())
                .usedAmount(BigDecimal.ZERO)
                .deleted(false)
                .build();
    }

    public CardCreditInvoiceResponse toResponse(CreditInvoice entity) {
        return new CardCreditInvoiceResponse(
                entity.getId(), entity.getCardId(), entity.getCreditId(), CardType.CREDIT,
                entity.getInvoiceNumber(), entity.getCurrency(), entity.getStatus(),
                entity.getBalance(), entity.getDeleted(), entity.getCreatedAt(),
                entity.getUpdatedAt(), entity.getDeletedAt(), entity.getDeletedBy(),
                entity.getCreditLimit()
        );
    }

    public List<CardCreditInvoiceResponse> toResponseList(List<CreditInvoice> entities) {
        return entities.stream().map(this::toResponse).toList();
    }
}
