package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.request.CreditInvoiceCreateRequest;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.enums.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CreditInvoiceMapper {

    public CreditInvoice toEntity(CreditInvoiceCreateRequest request) {
        return CreditInvoice.builder()
                .creditId(request.creditId())
                .creditType(request.creditType())
                .invoiceType(InvoiceType.CREDIT)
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

    public CreditInvoiceResponse toResponse(CreditInvoice entity) {
        return new CreditInvoiceResponse(
                entity.getId(),
                entity.getCreditId(),
                entity.getCreditId(),
                entity.getCreditType(),
                entity.getInvoiceNumber(),
                entity.getCurrency(),
                entity.getStatus(),
                entity.getBalance(),
                entity.getDeleted(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt(),
                entity.getDeletedBy(),
                entity.getCreditLimit(),
                entity.getAvailableCredit()
        );
    }

    public List<CreditInvoiceResponse> toResponseList(List<CreditInvoice> entities) {
        return entities.stream().map(this::toResponse).toList();
    }
}
