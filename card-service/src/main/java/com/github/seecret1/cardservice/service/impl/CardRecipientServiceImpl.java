package com.github.seecret1.cardservice.service.impl;

import com.github.seecret1.cardservice.dto.recipient.CardRecipientResponse;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.exception.CardNotFoundException;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.service.CardRecipientService;
import com.github.seecret1.cardservice.utils.CardHashUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class CardRecipientServiceImpl implements CardRecipientService {

    private final CardRepository cardRepository;

    @Override
    @Transactional(readOnly = true)
    public CardRecipientResponse resolve(String cardNumber) {
        log.debug("Resolving recipient card");
        var card = cardRepository.findByNumberHash(CardHashUtils.hash(cardNumber))
                .orElseThrow(() -> {
                    log.debug("Recipient card was not found");
                    return new CardNotFoundException("Recipient card not found");
                });

        if ((card.getStatus() != CardStatus.ACTIVE && card.getStatus() != CardStatus.EXTENDED)
                || card.getDateExpiry() == null
                || card.getDateExpiry().isBefore(LocalDate.now())
                || card.getInvoiceId() == null
                || card.getInvoiceId().isBlank()) {
            log.debug("Recipient card is unavailable: cardId={}, status={}",
                    card.getId(), card.getStatus());
            throw new CardNotFoundException("Recipient card is unavailable");
        }
        log.debug("Recipient card resolved: cardId={}, invoiceId={}",
                card.getId(), card.getInvoiceId());
        return new CardRecipientResponse(card.getInvoiceId());
    }
}
