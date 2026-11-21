package com.github.seecret1.invoice_service.mapper;

import com.github.seecret1.invoice_service.dto.message.BaseMessage;
import com.github.seecret1.invoice_service.dto.order.OrderInvoiceDto;
import com.github.seecret1.invoice_service.dto.response.CreditInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.CardInvoiceResponse;
import com.github.seecret1.invoice_service.dto.response.InvoiceResponse;
import com.github.seecret1.invoice_service.entity.CardInvoice;
import com.github.seecret1.invoice_service.entity.CreditInvoice;
import com.github.seecret1.invoice_service.entity.enums.InvoiceType;
import com.github.seecret1.invoice_service.entity.enums.OrderStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    public InvoiceResponse toInvoiceResponse(CardInvoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getCardId(), invoice.getInvoiceType(),
                invoice.getInvoiceNumber(), invoice.getCurrency(), invoice.getStatus(),
                invoice.getBalance(), invoice.getDeleted(), invoice.getBalance(),
                null, null, null, invoice.getSpendingLimit(), invoice.getFreeLimit());
    }

    public InvoiceResponse toInvoiceResponse(CreditInvoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getCreditId(), InvoiceType.CREDIT,
                invoice.getInvoiceNumber(), invoice.getCurrency(), invoice.getStatus(),
                invoice.getBalance(), invoice.getDeleted(),
                invoice.getAvailableCredit() == null
                        ? invoice.getBalance()
                        : invoice.getBalance().add(invoice.getAvailableCredit()),
                invoice.getCreditLimit(), invoice.getAvailableCredit(), invoice.getUsedAmount(),
                null, null);
    }

    public BaseMessage toResponse(OrderInvoiceDto request, OrderStatus status, String message, Object data) {
        return BaseMessage.builder()
                .traceId(request.getTraceId())
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .productId(request.getProductId())
                .orderType(request.getOrderType())
                .status(status)
                .message(message)
                .data(data)
                .timestamp(java.time.Instant.now())
                .build();
    }

    public List<InvoiceResponse> toDebitInvoiceResponseList(List<CardInvoiceResponse> cardInvoiceResponses) {
        return cardInvoiceResponses.stream().map(this::toDebitInvoiceResponse).toList();
    }

    public InvoiceResponse toDebitInvoiceResponse(CardInvoiceResponse response) {
        return new InvoiceResponse(
                response.id(),
                response.cardId(),
                response.invoiceType(),
                response.invoiceNumber(),
                response.currency(),
                response.status(),
                response.balance(),
                response.deleted(),
                response.balance(),
                null,
                null,
                null,
                response.spendingLimit(),
                response.freeLimit()
        );
    }

    public List<InvoiceResponse> toCreditInvoiceResponseList(List<CreditInvoiceResponse> cardInvoiceResponses) {
        return cardInvoiceResponses.stream().map(this::toCreditInvoiceResponse).toList();
    }

    public InvoiceResponse toCreditInvoiceResponse(CreditInvoiceResponse response) {
        return new InvoiceResponse(
                response.id(),
                response.cardId(),
                InvoiceType.CREDIT,
                response.invoiceNumber(),
                response.currency(),
                response.status(),
                response.balance(),
                response.deleted(),
                response.availableCredit() == null
                        ? response.balance()
                        : response.balance().add(response.availableCredit()),
                response.creditLimit(),
                response.availableCredit(),
                response.creditLimit() == null || response.availableCredit() == null
                        ? null
                        : response.creditLimit().subtract(response.availableCredit()),
                null,
                null
        );
    }
}
