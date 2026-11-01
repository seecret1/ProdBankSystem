package com.github.seecret1.cardservice.mapper;

import com.github.seecret1.cardservice.dto.order.message.OrderDto;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.CardActionRequest;
import com.github.seecret1.cardservice.entity.enums.CardAction;
import com.github.seecret1.cardservice.entity.enums.CardActionStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;

@Component
public final class CardActionMapper {

    public OrderUpdateCardDto toUpdateCardDto(CardActionRequest request) {
        var dto = new OrderUpdateCardDto();
        dto.setTraceId(request.getId());
        dto.setOrderType(OrderDto.OrderType.CARD);
        dto.setUserId(request.getUserId());
        dto.setCardId(request.getCardId());
        dto.setCardType(request.getCardType());
        dto.setInvoiceId(request.getInvoiceId());
        dto.setAction(request.getAction());
        dto.setDateExpiry(request.getDateExpiry());
        dto.setStatus(request.getStatus());
        dto.setMessage(request.getMessage());
        dto.setCreatedAt(request.getCreatedAt());
        return dto;
    }

    public CardActionRequest toCardActionRequest(CardAction action, Card card, String id, LocalDate target) {
        return CardActionRequest.builder()
                .id(id)
                .cardId(card.getId())
                .userId(card.getUserId())
                .invoiceId(card.getInvoiceId())
                .cardType(card.getType())
                .action(action)
                .dateExpiry(target)
                .status(CardActionStatus.PENDING)
                .createdAt(Instant.now())
                .build();
    }
}
