package com.github.seecret1.payment_service.service.impl;

import com.github.seecret1.common.utils.CardLookupKeyUtils;
import com.github.seecret1.common.utils.PhoneLookupKeyUtils;
import com.github.seecret1.payment_service.dto.recipient.RecipientCardEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientInvoiceEvent;
import com.github.seecret1.payment_service.dto.recipient.RecipientUserEvent;
import com.github.seecret1.payment_service.entity.RecipientCard;
import com.github.seecret1.payment_service.entity.RecipientInvoice;
import com.github.seecret1.payment_service.entity.RecipientUser;
import com.github.seecret1.payment_service.repository.RecipientCardRepository;
import com.github.seecret1.payment_service.repository.RecipientInvoiceRepository;
import com.github.seecret1.payment_service.repository.RecipientUserRepository;
import com.github.seecret1.payment_service.service.RecipientDirectoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

@Service
@Slf4j
public class RecipientDirectoryServiceImpl implements RecipientDirectoryService {

    private final RecipientUserRepository recipientUserRepository;

    private final RecipientInvoiceRepository recipientInvoiceRepository;

    private final RecipientCardRepository recipientCardRepository;

    private final String phoneHmacSecret;

    private final String cardHmacSecret;

    public RecipientDirectoryServiceImpl(
            RecipientUserRepository recipientUserRepository,
            RecipientInvoiceRepository recipientInvoiceRepository,
            RecipientCardRepository recipientCardRepository,
            @Value("${app.recipient.phone-hmac-secret}") String phoneHmacSecret,
            @Value("${app.recipient.card-hmac-secret}") String cardHmacSecret
    ) {
        PhoneLookupKeyUtils.validateSecret(phoneHmacSecret);
        CardLookupKeyUtils.validateSecret(cardHmacSecret);
        this.recipientUserRepository = recipientUserRepository;
        this.recipientInvoiceRepository = recipientInvoiceRepository;
        this.recipientCardRepository = recipientCardRepository;
        this.phoneHmacSecret = phoneHmacSecret;
        this.cardHmacSecret = cardHmacSecret;
    }

    @Override
    @Transactional(readOnly = true)
    public String resolveInvoiceIdByCard(String cardNumber) {
        log.debug("Resolving recipient invoice by card lookup");
        String lookupKey = CardLookupKeyUtils.create(cardNumber, cardHmacSecret);
        String invoiceId = recipientCardRepository
                .findByCardLookupKeyAndActiveTrueAndDateExpiryGreaterThanEqual(lookupKey, LocalDate.now())
                .map(RecipientCard::getInvoiceId)
                .filter(id -> id != null && !id.isBlank())
                .orElseThrow(() -> new IllegalArgumentException("Recipient card is unavailable"));
        log.debug("Recipient invoice resolved by card: invoiceId={}", invoiceId);
        return invoiceId;
    }

    @Override
    @Transactional(readOnly = true)
    public String resolveInvoiceId(String phoneNumber, String currency) {
        log.debug("Resolving recipient invoice by phone lookup: currency={}", currency);
        var lookupKey = PhoneLookupKeyUtils.create(phoneNumber, phoneHmacSecret);
        var user = recipientUserRepository.findByPhoneLookupKeyAndActiveTrue(lookupKey)
                .orElseThrow(() -> new IllegalArgumentException("Recipient is unavailable"));
        String invoiceId = recipientInvoiceRepository
                .findByUserIdAndCurrencyAndActiveTrue(user.getUserId(), currency)
                .map(RecipientInvoice::getPrimaryInvoiceId)
                .filter(id -> id != null && !id.isBlank())
                .orElseThrow(() -> new IllegalArgumentException("Recipient has no active primary invoice"));
        log.debug("Recipient invoice resolved: userId={}, invoiceId={}, currency={}",
                user.getUserId(), invoiceId, currency);
        return invoiceId;
    }

    @Override
    @Transactional
    public void apply(RecipientUserEvent event) {
        var entity = recipientUserRepository.findById(event.userId())
                .orElseGet(() -> getDefaultRecipientUser(event.userId()));
        if (entity.getEventVersion() >= event.version()) {
            log.debug("Skipping stale recipient user event: eventId={}, userId={}, version={}, currentVersion={}",
                    event.eventId(), event.userId(), event.version(), entity.getEventVersion());
            return;
        }
        entity.setPhoneLookupKey(event.phoneLookupKey());
        entity.setActive(event.active());
        entity.setEventVersion(event.version());
        entity.setUpdatedAt(event.occurredAt() == null ? Instant.now() : event.occurredAt());
        recipientUserRepository.save(entity);
        log.debug("Recipient user event applied: eventId={}, userId={}, active={}, version={}",
                event.eventId(), event.userId(), event.active(), event.version());
    }

    @Override
    @Transactional
    public void apply(RecipientInvoiceEvent event) {
        String id = event.userId() + ":" + event.currency();
        var entity = recipientInvoiceRepository.findById(id)
                .orElseGet(() -> getDefaultRecipientInvoice(id));
        if (entity.getEventVersion() >= event.version()) {
            log.debug("Skipping stale recipient invoice event: eventId={}, aggregateId={}, version={}, currentVersion={}",
                    event.eventId(), id, event.version(), entity.getEventVersion());
            return;
        }
        entity.setUserId(event.userId());
        entity.setCurrency(event.currency());
        entity.setPrimaryInvoiceId(event.primaryInvoiceId());
        entity.setActive(event.active());
        entity.setEventVersion(event.version());
        entity.setUpdatedAt(event.occurredAt() == null ? Instant.now() : event.occurredAt());
        recipientInvoiceRepository.save(entity);
        log.debug("Recipient invoice event applied: eventId={}, aggregateId={}, active={}, version={}",
                event.eventId(), id, event.active(), event.version());
    }

    @Override
    @Transactional
    public void apply(RecipientCardEvent event) {
        var entity = recipientCardRepository.findById(event.cardId())
                .orElseGet(() -> getDefaultRecipientCard(event.cardId()));
        if (entity.getEventVersion() >= event.version()) {
            log.debug("Skipping stale recipient card event: eventId={}, cardId={}, version={}, currentVersion={}",
                    event.eventId(), event.cardId(), event.version(), entity.getEventVersion());
            return;
        }
        entity.setCardLookupKey(event.cardLookupKey());
        entity.setInvoiceId(event.invoiceId());
        entity.setActive(event.active());
        entity.setDateExpiry(event.dateExpiry());
        entity.setEventVersion(event.version());
        entity.setUpdatedAt(event.occurredAt() == null ? Instant.now() : event.occurredAt());
        recipientCardRepository.save(entity);
        log.debug("Recipient card event applied: eventId={}, cardId={}, active={}, version={}",
                event.eventId(), event.cardId(), event.active(), event.version());
    }

    private RecipientInvoice getDefaultRecipientInvoice(String id) {
        return RecipientInvoice.builder()
                .id(id)
                .eventVersion(-1)
                .build();
    }

    private RecipientUser getDefaultRecipientUser(String userId) {
        return RecipientUser.builder()
                .userId(userId)
                .eventVersion(-1)
                .build();
    }

    private RecipientCard getDefaultRecipientCard(String cardId) {
        return RecipientCard.builder()
                .cardId(cardId)
                .eventVersion(-1)
                .build();
    }
}
