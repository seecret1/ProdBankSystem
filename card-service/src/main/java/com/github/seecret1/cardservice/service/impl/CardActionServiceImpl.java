package com.github.seecret1.cardservice.service.impl;

import com.github.seecret1.cardservice.config.custom.DateExpiryProperties;
import com.github.seecret1.cardservice.dto.order.message.OrderUpdateCardDto;
import com.github.seecret1.cardservice.entity.*;
import com.github.seecret1.cardservice.entity.enums.*;
import com.github.seecret1.cardservice.exception.CardActionConflictException;
import com.github.seecret1.cardservice.exception.CardActionNotFoundException;
import com.github.seecret1.cardservice.exception.CardDeletedException;
import com.github.seecret1.cardservice.exception.CardNotFoundException;
import com.github.seecret1.cardservice.exception.InvalidCardActionException;
import com.github.seecret1.cardservice.exception.LimitException;
import com.github.seecret1.cardservice.mapper.CardActionMapper;
import com.github.seecret1.cardservice.repository.*;
import com.github.seecret1.cardservice.service.CardActionService;
import com.github.seecret1.cardservice.service.RecipientCardEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CardActionServiceImpl implements CardActionService {

    private final CardActionMapper cardActionMapper;

    private final CardRepository cardRepository;

    private final CardActionRequestRepository cardActionRepository;

    private final DateExpiryProperties expiryProperties;

    private final RecipientCardEventService recipientCardEventService;

    @Transactional
    @CacheEvict(value = "cardActionById", allEntries = true)
    public OrderUpdateCardDto request(String cardId, CardAction action, String requestId) {
        if (action == null) {
            throw new InvalidCardActionException("Card action must be specified");
        }

        var card = cardRepository.findByIdUseLock(cardId)
                .orElseThrow(() -> new CardNotFoundException(
                        "Card not found by ID: " + cardId
                ));

        String operationId = requestId == null || requestId.isBlank()
                ? UUID.randomUUID().toString()
                : requestId;

        var previous = cardActionRepository.findById(operationId);
        if (previous.isPresent()) {
            var saved = previous.get();
            if (!saved.getCardId().equals(cardId) || saved.getAction() != action) {
                throw new CardActionConflictException("Request ID already used for another action");
            }
            return cardActionMapper.toUpdateCardDto(saved);
        }
        validateCard(card, action);
        if (cardActionRepository.existsByCardIdAndStatus(cardId, CardActionStatus.PENDING)) {
            throw new CardActionConflictException("Another card action is in progress");
        }
        LocalDate target = null;
        if (action == CardAction.EXTENDING) {
            Integer years = expiryProperties.getExtendLimit(card.getType());
            if (years == null || years <= 0) {
                throw new LimitException("Invalid card extension limit for card type: " + card.getType());
            }
            LocalDate base = card.getDateExpiry().isAfter(LocalDate.now())
                    ? card.getDateExpiry()
                    : LocalDate.now();
            target = base.plusYears(years);
        }
        var request = cardActionMapper.toCardActionRequest(action, card, operationId, target);
        return cardActionMapper.toUpdateCardDto(cardActionRepository.save(request));
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "cardActionById", key = "#id")
    public OrderUpdateCardDto findById(String id) {
        if (id == null || id.isBlank()) {
            throw new InvalidCardActionException("Card action ID must be specified");
        }
        var request = cardActionRepository.findById(id)
                .orElseThrow(() -> new CardActionNotFoundException(
                        "Card action not found by ID: " + id
                ));
        return cardActionMapper.toUpdateCardDto(request);
    }

    @Transactional
    @CacheEvict(
            value = {
                    "cardAll",
                    "cardOnlyNotDeleted",
                    "cardYour",
                    "cardFilter",
                    "cardById",
                    "cardByNumber",
                    "cardByIdIncludingDeleted",
                    "cardActionById"
            },
            allEntries = true
    )
    public OrderUpdateCardDto complete(OrderUpdateCardDto result) {
        if (result == null || result.getTraceId() == null || result.getTraceId().isBlank()) {
            throw new InvalidCardActionException("Card action result must contain traceId");
        }
        var request = cardActionRepository.findLockedById(result.getTraceId())
                .orElseThrow(() -> new CardActionNotFoundException(
                        "Request not found by traceId: " + result.getTraceId()
                ));

        if (!Objects.equals(request.getCardId(), result.getCardId())
                || !Objects.equals(request.getInvoiceId(), result.getInvoiceId())
                || !Objects.equals(request.getUserId(), result.getUserId())
                || request.getAction() != result.getAction()
                || !Objects.equals(request.getDateExpiry(), result.getDateExpiry())
        ) {
            throw new InvalidCardActionException("Card action result does not match request");
        }
        if (request.getStatus() != CardActionStatus.PENDING) {
            return cardActionMapper.toUpdateCardDto(request);
        }
        if (result.getStatus() != CardActionStatus.SUCCESS
                && result.getStatus() != CardActionStatus.REJECTED) {
            throw new InvalidCardActionException("Unexpected card action result status: " + result.getStatus());
        }
        if (result.getStatus() == CardActionStatus.SUCCESS) {
            if (request.getAction() == CardAction.EXTENDING) {
                var card = cardRepository.findByIdUseLock(request.getCardId())
                        .orElseThrow(() -> new CardNotFoundException(
                                "Card not found by ID: " + request.getCardId()
                        ));
                if (!Objects.equals(card.getInvoiceId(), request.getInvoiceId())) {
                    throw new CardActionConflictException("Card invoice changed while action was in progress");
                }
                card.setDateExpiry(request.getDateExpiry());
                card.setStatus(CardStatus.EXTENDED);
                cardRepository.save(card);
                recipientCardEventService.enqueue(card);
            }
        }
        request.setStatus(result.getStatus());
        request.setMessage(result.getMessage());
        cardActionRepository.save(request);
        return cardActionMapper.toUpdateCardDto(request);
    }

    private void validateCard(Card card, CardAction action) {
        if (action == CardAction.EXTENDING) {
            Integer minAfterYears = expiryProperties.getLimitMinAfterYears();
            if (minAfterYears == null || minAfterYears < 0) {
                throw new LimitException("Invalid minimum period for card extension");
            }
            if (card.getDateExpiry() == null
                    || card.getDateExpiry().isBefore(LocalDate.now())
                    || card.getDateExpiry().isAfter(LocalDate.now().plusYears(minAfterYears))) {
                throw new CardActionConflictException(
                        "Продление доступно только для карт, срок действия которых скоро истекает"
                );
            }
        }
        if (Boolean.TRUE.equals(card.getDeleted())) {
            throw new CardDeletedException("Card with ID %s is deleted", card.getId());
        }
        if (card.getInvoiceId() == null || card.getStatus() == CardStatus.PENDING) {
            throw new CardActionConflictException("Card is not ready for an action");
        }
    }
}
