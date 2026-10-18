package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.config.custom.DateExpiryProperties;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.dto.order.message.OrderDto;
import com.github.seecret1.cardservice.entity.*;
import com.github.seecret1.cardservice.entity.enums.*;
import com.github.seecret1.cardservice.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CardActionService {
    private final CardRepository cards;
    private final CardActionRequestRepository requests;
    private final DateExpiryProperties expiryProperties;

    @Transactional
    public OrderUpdateCardDto request(String cardId, CardAction action, String actorId, boolean admin, String requestId) {
        var card = cards.findByIdUseLock(cardId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));

        checkAccess(card.getUserId(), actorId, admin);
        String id;
        try {
            id = requestId == null
                    ? UUID.randomUUID().toString()
                    : UUID.fromString(requestId).toString();
        }
        catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key must be a UUID");
        }
        var previous = requests.findById(id);
        if (previous.isPresent()) {
            var saved = previous.get();
            if (!saved.getCardId().equals(cardId) || saved.getAction() != action) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Request ID already used for another action");
            }
            return toDto(saved);
        }
        validateCard(card, action);
        if (requests.existsByCardIdAndStatus(cardId, CardActionStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another card action is in progress");
        }
        LocalDate target = null;
        if (action == CardAction.EXTENDING) {
            Integer years = expiryProperties.getExtendLimit(card.getType());
            if (years == null || years <= 0) throw new IllegalStateException("Invalid card extension limit");
            LocalDate base = card.getDateExpiry().isAfter(LocalDate.now()) ? card.getDateExpiry() : LocalDate.now();
            target = base.plusYears(years);
        }
        var request = CardActionRequest.builder().id(id).cardId(cardId).userId(card.getUserId())
                .invoiceId(card.getInvoiceId()).cardType(card.getType()).action(action).dateExpiry(target)
                .status(CardActionStatus.PENDING).createdAt(Instant.now()).build();
        return toDto(requests.save(request));
    }

    @Transactional(readOnly = true)
    public OrderUpdateCardDto get(String id, String actorId, boolean admin) {
        var request = requests.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card action not found"));
        checkAccess(request.getUserId(), actorId, admin);
        return toDto(request);
    }

    @Transactional
    @CacheEvict(value = {"${app.cache.cache-names.cardAll}", "${app.cache.cache-names.cardOnlyNotDeleted}",
            "${app.cache.cache-names.cardYour}", "${app.cache.cache-names.cardFilter}",
            "${app.cache.cache-names.cardById}", "${app.cache.cache-names.cardByNumber}"}, allEntries = true)
    public OrderUpdateCardDto complete(OrderUpdateCardDto result) {
        var request = requests.findLockedById(result.getTraceId()).orElseThrow();
        if (!request.getCardId().equals(result.getCardId()) || !request.getInvoiceId().equals(result.getInvoiceId())
                || !request.getUserId().equals(result.getUserId()) || request.getAction() != result.getAction()
                || !Objects.equals(request.getDateExpiry(), result.getDateExpiry())) {
            throw new IllegalArgumentException("Card action result does not match request");
        }
        if (request.getStatus() != CardActionStatus.PENDING) return toDto(request);
        if (result.getStatus() != CardActionStatus.SUCCESS
                && result.getStatus() != CardActionStatus.REJECTED) {
            throw new IllegalArgumentException("Unexpected card action result");
        }
        if (result.getStatus() == CardActionStatus.SUCCESS) {
            if (request.getAction() == CardAction.EXTENDING) {
                var card = cards.findByIdUseLock(request.getCardId()).orElseThrow();
                if (!card.getInvoiceId().equals(request.getInvoiceId())) {
                    throw new IllegalStateException("Invoice changed");
                }
                card.setDateExpiry(request.getDateExpiry());
                card.setStatus(CardStatus.EXTENDED);
                cards.save(card);
            }
        }
        request.setStatus(result.getStatus());
        request.setMessage(result.getMessage());
        requests.save(request);
        return toDto(request);
    }

    private void validateCard(Card card, CardAction action) {
        if (action == CardAction.EXTENDING && (card.getDateExpiry() == null
                || card.getDateExpiry().isBefore(LocalDate.now())
                || card.getDateExpiry().isAfter(LocalDate.now().plusYears(1)))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Продление доступно только для карт, срок действия которых истекает в течение года");
        }
        if (action == null || card.getInvoiceId() == null || card.getStatus() == CardStatus.PENDING
                || Boolean.TRUE.equals(card.getDeleted())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card is not ready for an action");
        }
    }

    private void checkAccess(String owner, String actorId, boolean admin) {
        if (!admin && !owner.equals(actorId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
    }

    public OrderUpdateCardDto toDto(CardActionRequest request) {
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
}
