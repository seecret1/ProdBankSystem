package com.github.seecret1.payment_service.service;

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
import com.github.seecret1.payment_service.service.impl.RecipientDirectoryServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RecipientDirectoryServiceImplTest {
    private static final String PHONE_HMAC_SECRET =
            "test-recipient-phone-hmac-secret-123456789";
    private static final String CARD_HMAC_SECRET =
            "test-recipient-card-hmac-secret-1234567890";

    private final RecipientUserRepository users = mock(RecipientUserRepository.class);
    private final RecipientInvoiceRepository invoices = mock(RecipientInvoiceRepository.class);
    private final RecipientCardRepository cards = mock(RecipientCardRepository.class);
    private final RecipientDirectoryServiceImpl service =
            new RecipientDirectoryServiceImpl(
                    users, invoices, cards, PHONE_HMAC_SECRET, CARD_HMAC_SECRET);

    @Test
    void resolvesPrimaryInvoiceLocally() {
        String key = PhoneLookupKeyUtils.create("+7 (999) 123-45-67", PHONE_HMAC_SECRET);
        when(users.findByPhoneLookupKeyAndActiveTrue(key))
                .thenReturn(Optional.of(RecipientUser.builder().userId("user").active(true).build()));
        when(invoices.findByUserIdAndCurrencyAndActiveTrue("user", "RUB"))
                .thenReturn(Optional.of(RecipientInvoice.builder()
                        .primaryInvoiceId("invoice").active(true).build()));

        assertThat(service.resolveInvoiceId("89991234567", "RUB")).isEqualTo("invoice");
    }

    @Test
    void ignoresOlderUserEvent() {
        var current = RecipientUser.builder().userId("user").eventVersion(10).build();
        when(users.findById("user")).thenReturn(Optional.of(current));

        service.apply(new RecipientUserEvent("event", "user", "old", true, 9, Instant.now()));

        verify(users, never()).save(any());
    }

    @Test
    void resolvesCardInvoiceLocally() {
        String key = CardLookupKeyUtils.create("2200 0000 0000 0004", CARD_HMAC_SECRET);
        when(cards.findByCardLookupKeyAndActiveTrueAndDateExpiryGreaterThanEqual(
                key, LocalDate.now()))
                .thenReturn(Optional.of(RecipientCard.builder()
                        .invoiceId("card-invoice")
                        .active(true)
                        .dateExpiry(LocalDate.now().plusYears(1))
                        .build()));

        assertThat(service.resolveInvoiceIdByCard("2200000000000004"))
                .isEqualTo("card-invoice");
    }

    @Test
    void appliesNewCardEvent() {
        when(cards.findById("card")).thenReturn(Optional.empty());

        service.apply(new RecipientCardEvent(
                "event", "card", "lookup", "invoice", true,
                LocalDate.now().plusYears(1), 1, Instant.now()));

        verify(cards).save(argThat(card -> card.getCardId().equals("card")
                && card.getInvoiceId().equals("invoice") && card.isActive()));
    }

    @Test
    void appliesNewInvoiceEvent() {
        when(invoices.findById("user:RUB")).thenReturn(Optional.empty());

        service.apply(new RecipientInvoiceEvent(
                "event", "user", "RUB", "invoice", true, 1, Instant.now()));

        verify(invoices).save(argThat(invoice -> invoice.getId().equals("user:RUB")
                && invoice.getPrimaryInvoiceId().equals("invoice") && invoice.isActive()));
    }
}
