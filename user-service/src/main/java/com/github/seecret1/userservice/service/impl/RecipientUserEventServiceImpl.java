package com.github.seecret1.userservice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.common.utils.PhoneLookupKeyUtils;
import com.github.seecret1.userservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.userservice.dto.outbox.RecipientUserEvent;
import com.github.seecret1.userservice.entity.RecipientEventsOutbox;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.exception.PhoneNumberUnavailableException;
import com.github.seecret1.userservice.repository.PersonEventOutboxRepository;
import com.github.seecret1.userservice.service.RecipientUserEventService;
import com.github.seecret1.userservice.utils.EncryptionUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Slf4j
public class RecipientUserEventServiceImpl implements RecipientUserEventService {

    private final PersonEventOutboxRepository personEventOutboxRepository;

    private final EncryptionUtils encryptionUtils;

    private final ObjectMapper objectMapper;

    private final String phoneHmacSecret;

    private final KafkaProperties kafkaProperties;

    public RecipientUserEventServiceImpl(
            PersonEventOutboxRepository personEventOutboxRepository,
            EncryptionUtils encryptionUtils,
            ObjectMapper objectMapper,
            @Value("${app.recipient.phone-hmac-secret}") String phoneHmacSecret,
            KafkaProperties kafkaProperties
    ) {
        PhoneLookupKeyUtils.validateSecret(phoneHmacSecret);
        this.personEventOutboxRepository = personEventOutboxRepository;
        this.encryptionUtils = encryptionUtils;
        this.objectMapper = objectMapper;
        this.phoneHmacSecret = phoneHmacSecret;
        this.kafkaProperties = kafkaProperties;
    }

    @Override
    @Transactional
    public void enqueue(User user, String encryptedPhoneNumber) {
        String phone = decryptPhone(encryptedPhoneNumber);
        String lookupKey = PhoneLookupKeyUtils.create(phone, phoneHmacSecret);
        boolean active = !Boolean.TRUE.equals(user.getDeleted()) && user.getStatus() == UserStatus.ACTIVE && lookupKey != null;
        long version = personEventOutboxRepository.nextEventVersion();
        String eventId = UUID.randomUUID().toString();

        var event = new RecipientUserEvent(eventId, user.getId(), lookupKey, active, version, Instant.now());
        log.debug("Enqueuing recipient user event: eventId={}, userId={}, active={}, version={}",
                eventId, user.getId(), active, version);
        try {
            personEventOutboxRepository.save(
                    RecipientEventsOutbox.builder()
                            .id(eventId)
                            .aggregateKey(user.getId())
                            .eventVersion(version)
                            .topic(kafkaProperties.getRecipientUsersTopic())
                            .payload(objectMapper.writeValueAsString(event))
                            .createdAt(event.occurredAt())
                            .retryCount(0)
                            .build()
            );
            log.debug("Recipient user event enqueued: eventId={}, userId={}",
                    eventId, user.getId());
        } catch (Exception exception) {
            log.error("Could not enqueue recipient user event: eventId={}, userId={}",
                    eventId, user.getId(), exception);
            throw new IllegalStateException("Could not create recipient user event", exception);
        }
    }

    @Override
    @Transactional
    public void enqueueInactive(String userId) {
        long version = personEventOutboxRepository.nextEventVersion();
        String eventId = UUID.randomUUID().toString();
        Instant occurredAt = Instant.now();

        var event = new RecipientUserEvent(
                eventId,
                userId,
                null,
                false,
                version,
                occurredAt
        );

        try {
            personEventOutboxRepository.save(
                    RecipientEventsOutbox.builder()
                            .id(eventId)
                            .aggregateKey(userId)
                            .eventVersion(version)
                            .topic(kafkaProperties.getRecipientUsersTopic())
                            .payload(objectMapper.writeValueAsString(event))
                            .createdAt(occurredAt)
                            .retryCount(0)
                            .build()
            );
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not create inactive recipient event", exception);
        }
    }

    private String decryptPhone(String encryptedPhoneNumber) {
        if (encryptedPhoneNumber == null || encryptedPhoneNumber.isBlank()) {
            throw new PhoneNumberUnavailableException("Phone number is missing or cannot be read");
        }
        try {
            return encryptionUtils.decrypt(encryptedPhoneNumber);
        } catch (RuntimeException exception) {
            throw new PhoneNumberUnavailableException(
                    "Phone number is missing or cannot be read",
                    exception
            );
        }
    }

}
