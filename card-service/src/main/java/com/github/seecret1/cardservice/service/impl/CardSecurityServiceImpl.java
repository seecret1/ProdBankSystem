package com.github.seecret1.cardservice.service.impl;

import com.github.seecret1.cardservice.config.security.CardSecurityProperties;
import com.github.seecret1.cardservice.dto.security.*;
import com.github.seecret1.cardservice.entity.*;
import com.github.seecret1.cardservice.exception.InvalidCardActionException;
import com.github.seecret1.cardservice.repository.*;
import com.github.seecret1.cardservice.service.CardSecurityService;
import com.github.seecret1.cardservice.utils.AuthUtils;
import com.github.seecret1.cardservice.utils.CardHashUtils;
import com.github.seecret1.cardservice.utils.SecureTokenGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardSecurityServiceImpl implements CardSecurityService {

    private final CardSecurityProperties cardSecurityProperties;

    private final CardRepository cardRepository;

    private final CardSecurityRepository securityRepository;

    private final CardOperationAuthorizationRepository authorizationRepository;

    private final PasswordEncoder cardPinPasswordEncoder;

    private final SecureTokenGenerator secureTokenGenerator;

    @Override
    @Transactional(readOnly = true)
    public CardSecuritySettingsResponse getSettings(String cardId, String userId) {
        log.debug("Getting card security settings: cardId={}, userId={}", cardId, userId);
        requireOwnedCard(cardId, userId);
        return securityRepository.findByCardId(cardId)
                .map(this::toResponse)
                .orElseGet(() -> toResponse(defaultSecurity(cardId)));
    }

    @Override
    @Transactional
    public CardSecuritySettingsResponse setPin(String cardId, String userId, String pin) {
        log.info("Setting card PIN: cardId={}, userId={}", cardId, userId);
        requireOwnedCard(cardId, userId);

        CardSecurity security = securityRepository.findByCardIdForUpdate(cardId)
                .orElseGet(() -> defaultSecurity(cardId));

        security.setPinHash(cardPinPasswordEncoder.encode(pin + cardSecurityProperties.getPinPepper()));
        security.setFailedAttempts(0);
        security.setLockedUntil(null);
        security.setUpdatedAt(Instant.now());
        CardSecuritySettingsResponse response = toResponse(securityRepository.save(security));
        log.info("Card PIN configured successfully: cardId={}, userId={}", cardId, userId);
        return response;
    }

    @Override
    @Transactional
    public CardSecuritySettingsResponse updateSettings(
            String cardId,
            String userId,
            CardSecuritySettingsRequest request
    ) {
        log.info("Updating card security settings: cardId={}, userId={}, requirePinForPayment={}",
                cardId, userId, request.requirePinForPayment());

        requireOwnedCard(cardId, userId);
        CardSecurity security = findOrCreate(cardId);

        if (request.requirePinForPayment() && security.getPinHash() == null) {
            throw new InvalidCardActionException("Set a PIN before enabling PIN protection");
        }
        security.setRequirePinForPayment(request.requirePinForPayment());
        security.setUpdatedAt(Instant.now());
        return toResponse(securityRepository.save(security));
    }

    @Override
    @Transactional
    public CardSecuritySettingsResponse removePin(String cardId, String userId) {
        log.info("Removing card PIN: cardId={}, userId={}", cardId, userId);
        requireOwnedCard(cardId, userId);

        CardSecurity security = findOrCreate(cardId);
        security.setPinHash(null);
        security.setRequirePinForPayment(false);
        security.setFailedAttempts(0);
        security.setLockedUntil(null);
        security.setUpdatedAt(Instant.now());

        CardSecuritySettingsResponse response = toResponse(securityRepository.save(security));

        log.info("Card PIN removed successfully: cardId={}, userId={}", cardId, userId);
        return response;
    }

    @Override
    @Transactional
    public CardAuthorizationResponse authorize(
            String cardId,
            String userId,
            CardAuthorizationRequest request
    ) {
        log.debug("Creating card operation authorization: cardId={}, userId={}, operationType={}",
                cardId, userId, request.operationType());

        String token = secureTokenGenerator.generate();
        Instant now = Instant.now();
        Instant expiresAt = now.plus(cardSecurityProperties.getAuthorizationTtl());

        authorizationRepository.save(CardOperationAuthorization.builder()
                .tokenHash(CardHashUtils.hashToken(token))
                .cardId(cardId)
                .userId(userId)
                .operationType(request.operationType())
                .amount(request.amount())
                .currency(request.currency())
                .createdAt(now)
                .expiresAt(expiresAt)
                .build());

        log.info("Card operation authorization created: cardId={}, userId={}, operationType={}, expiresAt={}",
                cardId, userId, request.operationType(), expiresAt);

        return new CardAuthorizationResponse(token, expiresAt);
    }

    @Override
    @Transactional
    public ConsumedCardAuthorizationResponse consume(
            String apiKey,
            ConsumeCardAuthorizationRequest request
    ) {
        if (!constantTimeEquals(cardSecurityProperties.getInternalApiKey(), apiKey)) {
            log.warn("Card operation authorization consume rejected: invalid internal API key");
            throw new AccessDeniedException("Invalid internal API key");
        }
        CardOperationAuthorization authorization = authorizationRepository
                .findByTokenHashForUpdate(CardHashUtils.hashToken(request.token()))
                .orElseThrow(() -> new InvalidCardActionException(
                        "Card authorization is invalid"
                ));

        Instant now = Instant.now();
        validate(request, authorization, now);
        Card card = cardRepository.findById(authorization.getCardId())
                .orElseThrow(() -> new InvalidCardActionException(
                        "Authorized card is not available"
                ));

        authorization.setUsedAt(now);
        authorizationRepository.save(authorization);
        log.info("Card operation authorization consumed: cardId={}, userId={}, operationType={}",
                card.getId(), authorization.getUserId(), authorization.getOperationType());

        return new ConsumedCardAuthorizationResponse(card.getId(), card.getInvoiceId());
    }

    private static void validate(
            ConsumeCardAuthorizationRequest request,
            CardOperationAuthorization authorization,
            Instant now
    ) {
        if (authorization.getUsedAt() != null || !authorization.getExpiresAt().isAfter(now)) {
            throw new InvalidCardActionException("Card authorization has expired or was already used");
        }
        if (!authorization.getUserId().equals(request.userId())
                || authorization.getOperationType() != request.operationType()
                || authorization.getAmount().compareTo(request.amount()) != 0
                || !authorization.getCurrency().equals(request.currency())) {
            throw new InvalidCardActionException("Card authorization does not match the operation");
        }
    }

    private CardSecurity findOrCreate(String cardId) {
        return securityRepository.findByCardId(cardId).orElseGet(() -> defaultSecurity(cardId));
    }

    private void requireOwnedCard(String cardId, String userId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new InvalidCardActionException(
                        "Card not found"
                ));
        AuthUtils.requireOwnedCard(card, userId);
    }

    private CardSecurity defaultSecurity(String cardId) {
        return CardSecurity.builder().cardId(cardId).updatedAt(Instant.now()).build();
    }

    private CardSecuritySettingsResponse toResponse(CardSecurity security) {
        Instant lockedUntil = security.getLockedUntil();
        return new CardSecuritySettingsResponse(
                security.getPinHash() != null,
                security.isRequirePinForPayment(),
                true,
                true,
                lockedUntil != null && lockedUntil.isAfter(Instant.now()),
                lockedUntil
        );
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) return false;
        return Objects.equals(expected, actual);
    }
}
