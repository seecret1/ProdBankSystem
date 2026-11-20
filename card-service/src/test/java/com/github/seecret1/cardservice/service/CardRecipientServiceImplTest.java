package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.exception.CardNotFoundException;
import com.github.seecret1.cardservice.repository.CardRepository;
import com.github.seecret1.cardservice.service.impl.CardRecipientServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CardRecipientServiceImplTest {

    private final CardRepository repository = mock(CardRepository.class);
    private final CardRecipientServiceImpl service = new CardRecipientServiceImpl(repository);

    @Test
    void returnsInvoiceForActiveCard() {
        var card = Card.builder()
                .status(CardStatus.ACTIVE)
                .dateExpiry(LocalDate.now().plusYears(1))
                .invoiceId("invoice")
                .build();
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.of(card));

        assertThat(service.resolve("2200000000000004").invoiceId()).isEqualTo("invoice");
    }

    @Test
    void rejectsUnavailableCard() {
        var card = Card.builder()
                .status(CardStatus.BLOCKED)
                .dateExpiry(LocalDate.now().plusYears(1))
                .invoiceId("invoice")
                .build();
        when(repository.findByNumberHash(anyString())).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> service.resolve("2200000000000004"))
                .isInstanceOf(CardNotFoundException.class);
    }
}
