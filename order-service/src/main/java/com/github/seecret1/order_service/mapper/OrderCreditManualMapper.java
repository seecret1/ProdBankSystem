package com.github.seecret1.order_service.mapper;

import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceResponse;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.enums.InvoiceType;
import com.github.seecret1.order_service.entity.enums.OrderStatus;
import com.github.seecret1.order_service.entity.enums.OrderType;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderCreditManualMapper {

    public OrderCredit toEntity(OrderCreditDto event, OrderStatus status) {
        return OrderCredit.builder()
                .traceId(event.getTraceId())
                .userId(event.getUserId())
                .creditId(event.getCreditId())
                .creditType(event.getCreditType())
                .creditLimit(event.getCreditLimit())
                .status(status)
                .comment(event.getComment())
                .requestTimestamp(event.getCreatedAt())
                .balance(event.getBalance())
                .currency(event.getCurrency())
                .deleted(false)
                .build();
    }

    public OrderCreditDto toDto(OrderCredit order) {
        return OrderCreditDto.builder()
                .traceId(order.getTraceId())
                .userId(order.getUserId())
                .orderType(OrderType.CREDIT)
                .creditId(order.getCreditId())
                .creditType(order.getCreditType())
                .creditLimit(order.getCreditLimit())
                .currency(order.getCurrency())
                .balance(order.getBalance())
                .createdAt(order.getCreatedAt())
                .comment(order.getComment())
                .build();
    }

    public OrderInvoiceDto toInvoiceDto(OrderCreditDto event, String orderId) {
        return OrderInvoiceDto.builder()
                .invoiceType(InvoiceType.CREDIT)
                .traceId(event.getTraceId())
                .userId(event.getUserId())
                .productId(event.getCreditId())
                .productType(event.getCreditType().toString())
                .orderId(orderId)
                .orderType(event.getOrderType())
                .currency(event.getCurrency())
                .balance(event.getBalance())
                .creditLimit(event.getCreditLimit())
                .comment(event.getComment())
                .createdAt(Instant.now())
                .build();
    }

    public OrderInvoiceResponse toResponse(OrderCredit order) {
        return new OrderInvoiceResponse(
                order.getInvoiceId(),
                Instant.now()
        );
    }

    public BaseMessage toMessage(OrderCredit order) {
        BaseMessage message = new BaseMessage();
        message.setTraceId(order.getTraceId());
        message.setUserId(order.getUserId());
        message.setOrderId(order.getId());
        message.setProductId(order.getCreditId());
        message.setStatus(order.getStatus());
        message.setData(toResponse(order));
        message.setMessage(order.getComment());
        message.setTimestamp(order.getRequestTimestamp());
        return message;
    }
}
