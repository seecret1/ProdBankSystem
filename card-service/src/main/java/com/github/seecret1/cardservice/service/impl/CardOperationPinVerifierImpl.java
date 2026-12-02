package com.github.seecret1.cardservice.service.impl;

import com.github.seecret1.cardservice.config.security.CardSecurityProperties;
import com.github.seecret1.cardservice.dto.security.CardAuthorizationRequest;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.CardSecurity;
import com.github.seecret1.cardservice.entity.enums.CardOperationType;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.exception.InvalidCardActionException;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.repository.CardSecurityRepository;
import com.github.seecret1.cardservice.service.CardOperationPinVerifier;
import com.github.seecret1.cardservice.utils.AuthUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardOperationPinVerifierImpl implements CardOperationPinVerifier {

    private final CardSecurityProperties cardSecurityProperties;

    private final CardRepository cardRepository;

    private final CardSecurityRepository securityRepository;

    private final PasswordEncoder cardPinPasswordEncoder;

    @Override
    @Transactional
    @CacheEvict(value = "cardSecuritySettings", allEntries = true)
    public void verify(String cardId, String userId, CardAuthorizationRequest request) {
        log.debug("Verifying card operation PIN: cardId={}, userId={}, operationType={}",
                cardId, userId, request.operationType());

        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new InvalidCardActionException(
                        "Card not found"
                ));

        AuthUtils.requireOwnedCard(card, userId);
        if (card.getStatus() != CardStatus.ACTIVE && card.getStatus() != CardStatus.EXTENDED) {
            log.warn("Card operation rejected because card is not active: cardId={}, status={}",
                    cardId, card.getStatus());
            throw new InvalidCardActionException("Card is not active");
        }

        CardSecurity security = securityRepository.findByCardIdForUpdate(cardId).orElse(null);
        if (!requiresPin(security, request.operationType())) {
            log.debug("PIN is not required for card operation: cardId={}, operationType={}",
                    cardId, request.operationType());
            return;
        }
        if (security == null || security.getPinHash() == null) {
            log.warn("PIN-protected operation rejected because PIN is not configured: cardId={}, operationType={}",
                    cardId, request.operationType());
            throw new InvalidCardActionException("Set a PIN before performing this operation");
        }
        verifyPin(security, request.pin());
        log.debug("Card operation PIN verified successfully: cardId={}, operationType={}",
                cardId, request.operationType());
    }

    private void verifyPin(CardSecurity security, String pin) {
        Instant now = Instant.now();
        if (security.getLockedUntil() != null && security.getLockedUntil().isAfter(now)) {
            log.warn("PIN verification rejected because PIN is locked: cardId={}, lockedUntil={}",
                    security.getCardId(), security.getLockedUntil());
            throw new InvalidCardActionException("PIN is temporarily locked");
        }
        if (pin != null && security.getPinHash() != null
                && cardPinPasswordEncoder.matches(
                        pin + cardSecurityProperties.getPinPepper(), security.getPinHash())) {
            security.setFailedAttempts(0);
            security.setLockedUntil(null);
            security.setUpdatedAt(now);
            securityRepository.save(security);
            return;
        }

        int attempts = security.getFailedAttempts() + 1;
        security.setFailedAttempts(attempts);

        if (attempts >= cardSecurityProperties.getMaxPinAttempts()) {
            security.setLockedUntil(now.plus(cardSecurityProperties.getPinLockDuration()));
            security.setFailedAttempts(0);
            log.warn("PIN locked after failed attempts: cardId={}, lockedUntil={}",
                    security.getCardId(), security.getLockedUntil());
        } else {
            log.warn("Invalid PIN attempt: cardId={}, failedAttempts={}",
                    security.getCardId(), attempts);
        }
        security.setUpdatedAt(now);
        securityRepository.save(security);
        throw new InvalidCardActionException("Invalid PIN");
    }

    private boolean requiresPin(CardSecurity security, CardOperationType type) {
        return switch (type) {
            case CARD_PAYMENT -> security != null && security.isRequirePinForPayment();
            case WITHDRAWAL, DEPOSIT -> true;
        };
    }
}
