package com.github.seecret1.order_service.mapper;

import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.*;
import com.github.seecret1.order_service.entity.enums.*;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
public class OrderCardActionManualMapper {

    public OrderCardAction toOrderCardAction(OrderCard order, OrderUpdateCardDto message) {
        return OrderCardAction.builder()
                .id(message.getTraceId())
                .orderId(order.getId())
                .cardId(order.getCardId())
                .invoiceId(order.getInvoiceId())
                .userId(order.getUserId())
                .cardType(order.getCardType().name())
                .action(message.getAction())
                .dateExpiry(message.getDateExpiry())
                .createdAt(Instant.now())
                .status(CardActionStatus.PENDING)
                .stage(CardActionStage.CHECKING)
                .build();
    }

    public OrderInvoiceDto toInvoice(OrderCardAction action) {
        return OrderInvoiceDto.builder()
                .traceId(action.getId())
                .orderId(action.getId())
                .orderType(OrderType.CARD)
                .userId(action.getUserId())
                .productId(action.getCardId())
                .productType(action.getCardType())
                .invoiceId(action.getInvoiceId())
                .invoiceType(InvoiceType.valueOf(action.getCardType()))
                .action(action.getAction())
                .dateExpiry(action.getDateExpiry())
                .createdAt(action.getCreatedAt())
                .build();
    }

    public OrderUpdateCardDto toCard(OrderCardAction action) {
        var dto = new OrderUpdateCardDto();
        dto.setTraceId(action.getId());
        dto.setOrderType(OrderType.CARD);
        dto.setUserId(action.getUserId());
        dto.setCardId(action.getCardId());
        dto.setCardType(CardType.valueOf(action.getCardType()));
        dto.setInvoiceId(action.getInvoiceId());
        dto.setAction(action.getAction());
        dto.setDateExpiry(action.getDateExpiry());
        dto.setCreatedAt(action.getCreatedAt());
        dto.setStatus(action.getStatus());
        dto.setMessage(action.getMessage());
        return dto;
    }
}
