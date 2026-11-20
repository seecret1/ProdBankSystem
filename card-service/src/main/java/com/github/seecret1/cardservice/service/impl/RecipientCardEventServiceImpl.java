package com.github.seecret1.cardservice.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.cardservice.dto.recipient.RecipientCardEvent;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.RecipientEventOutbox;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.repository.RecipientEventOutboxRepository;
import com.github.seecret1.cardservice.service.RecipientCardEventService;
import com.github.seecret1.common.utils.CardLookupKeyUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
public class RecipientCardEventServiceImpl implements RecipientCardEventService {

    private final RecipientEventOutboxRepository repository;

    private final ObjectMapper objectMapper;

    private final KafkaProperties kafkaProperties;

    private final String cardHmacSecret;

    public RecipientCardEventServiceImpl(
            RecipientEventOutboxRepository repository,
            ObjectMapper objectMapper,
            KafkaProperties kafkaProperties,
            @Value("${app.recipient.card-hmac-secret}") String cardHmacSecret
    ) {
        CardLookupKeyUtils.validateSecret(cardHmacSecret);
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.kafkaProperties = kafkaProperties;
        this.cardHmacSecret = cardHmacSecret;
    }

    @Override
    @Transactional
    public void enqueue(Card card) {
        enqueue(card, isAvailable(card));
    }

    @Override
    @Transactional
    public void enqueue(Card card, boolean active) {
        long version = repository.nextEventVersion();
        String eventId = UUID.randomUUID().toString();
        var event = new RecipientCardEvent(
                eventId,
                card.getId(),
                CardLookupKeyUtils.create(card.getNumber(), cardHmacSecret),
                card.getInvoiceId(),
                active,
                card.getDateExpiry(),
                version,
                Instant.now()
        );

        log.debug("Enqueuing recipient card event: eventId={}, cardId={}, active={}, version={}",
                eventId, card.getId(), active, version);
        try {
            repository.save(RecipientEventOutbox.builder()
                    .id(eventId)
                    .aggregateKey(card.getId())
                    .eventVersion(version)
                    .topic(kafkaProperties.getRecipientCardsTopic())
                    .payload(objectMapper.writeValueAsString(event))
                    .createdAt(event.occurredAt())
                    .retryCount(0)
                    .build());
            log.debug("Recipient card event enqueued: eventId={}, cardId={}", eventId, card.getId());
        } catch (Exception exception) {
            log.error("Could not enqueue recipient card event: eventId={}, cardId={}",
                    eventId, card.getId(), exception);
            throw new IllegalStateException("Could not create recipient card event", exception);
        }
    }

    private boolean isAvailable(Card card) {
        return !Boolean.TRUE.equals(card.getDeleted())
                && (card.getStatus() == CardStatus.ACTIVE || card.getStatus() == CardStatus.EXTENDED)
                && card.getInvoiceId() != null
                && !card.getInvoiceId().isBlank()
                && card.getDateExpiry() != null
                && !card.getDateExpiry().isBefore(LocalDate.now());
    }
}
