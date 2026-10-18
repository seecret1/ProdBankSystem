package com.github.seecret1.cardservice.mapper;

import com.github.seecret1.cardservice.config.custom.DateExpiryProperties;
import com.github.seecret1.cardservice.dto.request.CardRequest;
import com.github.seecret1.cardservice.dto.response.CardResponse;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import com.github.seecret1.cardservice.dto.order.message.OrderDto;
import com.github.seecret1.cardservice.utils.CardHashUtils;
import com.github.seecret1.cardservice.utils.CardMaskUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public final class CardMapper {

    private final DateExpiryProperties dateExpiryProperties;

    public List<CardResponse> toDtoResponseList(List<Card> cards) {
        List<CardResponse> dtoList = new ArrayList<>(cards.size());

        for (int i = 0; i < cards.size(); i++) {
            dtoList.add(toDtoResponse(cards.get(i)));
        }

        return dtoList;
    }

    public List<CardResponse> toYourDtoResponseList(List<Card> cards) {
        List<CardResponse> dtoList = new ArrayList<>(cards.size());

        for (int i = 0; i < cards.size(); i++) {
            dtoList.add(toYourDtoResponse(cards.get(i)));
        }

        return dtoList;
    }

    public CardResponse toDtoResponse(Card card) {
        return new CardResponse(
                CardMaskUtils.maskCardNumber(card.getNumber()),
                card.getType(),
                card.getPaymentSystem(),
                card.getDateActivation(),
                card.getDateExpiry(),
                card.getStatus(),
                card.getUserId(),
                card.getId(),
                card.getInvoiceId()
        );
    }

    public CardResponse toYourDtoResponse(Card card) {
        return new CardResponse(
                card.getNumber(),
                card.getType(),
                card.getPaymentSystem(),
                card.getDateActivation(),
                card.getDateExpiry(),
                card.getStatus(),
                card.getUserId(),
                card.getId(),
                card.getInvoiceId()
        );
    }

    public Card toEntity(CardRequest request, String number, String userId) {
        return Card.builder()
                .number(number)
                .type(request.type())
                .paymentSystem(request.paymentSystem())
                .numberHash(CardHashUtils.hash(number))
                .dateActivation(LocalDate.now())
                .dateExpiry(LocalDate.now().plusYears(dateExpiryProperties.getExpiryLimit(request.type())))
                .status(CardStatus.PENDING)
                .deleted(false)
                .userId(userId)
                .build();
    }

    public OrderCardDto toOrderCardDto(
            Card card,
            CardRequest request,
            String userId
    ) {
        String traceId = UUID.randomUUID().toString();
        OrderCardDto dto = new OrderCardDto();
        dto.setTraceId(traceId);
        dto.setUserId(userId);
        dto.setOrderType(OrderDto.OrderType.CARD);
        dto.setCardId(card.getId());
        dto.setCardType(card.getType());
        dto.setCardReceivingMethod(request.receivingMethod());
        dto.setDeliveryRequest(request.cardDeliveryRequest());
        dto.setCurrency(request.currency());
        dto.setBalance(request.balance());
        dto.setComment(request.comment());
        dto.setCreatedAt(Instant.now());
        return dto;
    }
}
