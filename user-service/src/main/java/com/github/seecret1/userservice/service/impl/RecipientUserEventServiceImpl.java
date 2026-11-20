package com.github.seecret1.userservice.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.common.utils.PhoneLookupKeyUtils;
import com.github.seecret1.userservice.config.kafka.properties.KafkaProperties;
import com.github.seecret1.userservice.dto.recipient.RecipientUserEvent;
import com.github.seecret1.userservice.entity.RecipientEventOutbox;
import com.github.seecret1.userservice.entity.User;
import com.github.seecret1.userservice.entity.enums.UserStatus;
import com.github.seecret1.userservice.exception.PhoneNumberUnavailableException;
import com.github.seecret1.userservice.repository.RecipientEventOutboxRepository;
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

    private final RecipientEventOutboxRepository recipientEventOutboxRepository;

    private final EncryptionUtils encryptionUtils;

    private final ObjectMapper objectMapper;

    private final String phoneHmacSecret;

    private final KafkaProperties kafkaProperties;

    public RecipientUserEventServiceImpl(
            RecipientEventOutboxRepository recipientEventOutboxRepository,
            EncryptionUtils encryptionUtils,
            ObjectMapper objectMapper,
            @Value("${app.recipient.phone-hmac-secret}") String phoneHmacSecret,
            KafkaProperties kafkaProperties
    ) {
        PhoneLookupKeyUtils.validateSecret(phoneHmacSecret);
        this.recipientEventOutboxRepository = recipientEventOutboxRepository;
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
        long version = recipientEventOutboxRepository.nextEventVersion();
        String eventId = UUID.randomUUID().toString();

        var event = new RecipientUserEvent(eventId, user.getId(), lookupKey, active, version, Instant.now());
        log.debug("Enqueuing recipient user event: eventId={}, userId={}, active={}, version={}",
                eventId, user.getId(), active, version);
        try {
            recipientEventOutboxRepository.save(
                    RecipientEventOutbox.builder()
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
