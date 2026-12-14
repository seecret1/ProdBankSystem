package com.github.seecret1.cardservice.service;

import com.github.seecret1.cardservice.config.custom.DateExpiryProperties;
import com.github.seecret1.cardservice.entity.*;
import com.github.seecret1.cardservice.entity.enums.*;
import com.github.seecret1.cardservice.mapper.CardActionMapper;
import com.github.seecret1.cardservice.repository.*;
import com.github.seecret1.cardservice.service.impl.CardActionService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import java.time.*;
import java.util.*;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardActionProcessingImplImplTest {
    private final CardRepository cards = mock(CardRepository.class);
    private final CardActionRequestRepository requests = mock(CardActionRequestRepository.class);
    private final DateExpiryProperties properties = mock(DateExpiryProperties.class);
    private final RecipientCardEventService recipientCardEventService =
            mock(RecipientCardEventService.class);
    private final com.github.seecret1.cardservice.service.CardActionService service = new CardActionService(
            new CardActionMapper(), cards, requests, properties, recipientCardEventService);
    private Card card;

    @BeforeEach void setup() {
        card = Card.builder().id("card").userId("owner").invoiceId("invoice").type(CardType.DEBIT)
                .status(CardStatus.ACTIVE).dateExpiry(LocalDate.now().plusYears(1)).deleted(false).build();
        when(cards.findByIdUseLock("card")).thenReturn(Optional.of(card));
        when(requests.save(any())).thenAnswer(c -> c.getArgument(0));
        when(properties.getLimitMinAfterYears()).thenReturn(1);
        for (CardType type : CardType.values()) when(properties.getExtendLimit(type)).thenReturn(2);
    }

    @Test void extensionIsQueuedAndDoesNotChangeExpiryBeforeApproval() {
        var previous = card.getDateExpiry();
        var result = service.request("card", CardAction.EXTENDING, null);
        assertThat(result.getDateExpiry()).isEqualTo(previous.plusYears(2));
        assertThat(result.getStatus()).isEqualTo(CardActionStatus.PENDING);
        assertThat(card.getDateExpiry()).isEqualTo(previous);
        verify(cards, never()).save(any());
    }

    @Test void expiredCardCannotBeExtended() {
        card.setDateExpiry(LocalDate.now().minusYears(3));
        card.setStatus(CardStatus.EXPIRED);
        assertThatThrownBy(() -> service.request("card", CardAction.EXTENDING, null))
                .hasMessageContaining("409");
        verify(requests, never()).save(any());
    }

    @Test void cannotExtendMoreThanOneYearBeforeExpiry() {
        card.setDateExpiry(LocalDate.now().plusYears(1).plusDays(1));
        assertThatThrownBy(() -> service.request("card", CardAction.EXTENDING, null))
                .hasMessageContaining("409");
        verify(requests, never()).save(any());
    }

    @Test void repeatedHttpRequestReturnsSameOperation() {
        var id = UUID.randomUUID().toString();
        var result = service.request("card", CardAction.EXTENDING, id);
        var capture = ArgumentCaptor.forClass(CardActionRequest.class);
        verify(requests).save(capture.capture());
        when(requests.findById(id)).thenReturn(Optional.of(capture.getValue()));
        var repeated = service.request("card", CardAction.EXTENDING, id);
        assertThat(repeated.getTraceId()).isEqualTo(result.getTraceId());
        assertThat(repeated.getDateExpiry()).isEqualTo(result.getDateExpiry());
        verify(requests, times(1)).save(any());
    }

    @ParameterizedTest @EnumSource(CardAction.class)
    void resultAppliesOnceAndDuplicateReturnsRecordedResult(CardAction action) {
        var result = service.request("card", action, null);
        var capture = ArgumentCaptor.forClass(CardActionRequest.class);
        verify(requests).save(capture.capture());
        when(requests.findLockedById(result.getTraceId())).thenReturn(Optional.of(capture.getValue()));
        result.setStatus(CardActionStatus.SUCCESS);
        service.complete(result);
        var expiry = card.getDateExpiry();
        service.complete(result);
        if (action == CardAction.EXTENDING) verify(cards, times(1)).save(card);
        else verify(cards, never()).save(any());
        assertThat(card.getDateExpiry()).isEqualTo(expiry);
        assertThat(card.getStatus()).isEqualTo(action == CardAction.EXTENDING
                ? CardStatus.EXTENDED : CardStatus.ACTIVE);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("cardTypesAndActions")
    void everyActionWorksForEveryCardType(CardType type, CardAction action) {
        card.setType(type);
        var result = service.request("card", action, null);
        var capture = ArgumentCaptor.forClass(CardActionRequest.class);
        verify(requests).save(capture.capture());
        var stored = capture.getValue();
        assertThat(stored.getCardType()).isEqualTo(type);
        when(requests.findLockedById(result.getTraceId())).thenReturn(Optional.of(stored));

        result.setStatus(CardActionStatus.SUCCESS);
        service.complete(result);

        assertThat(card.getStatus()).isEqualTo(action == CardAction.EXTENDING
                ? CardStatus.EXTENDED : CardStatus.ACTIVE);
        if (action == CardAction.EXTENDING) {
            assertThat(card.getDateExpiry()).isEqualTo(LocalDate.now().plusYears(3));
            verify(cards).save(card);
        } else {
            verify(cards, never()).save(any());
        }
    }

    @Test void rejectionDoesNotChangeCard() {
        var result = service.request("card", CardAction.EXTENDING, null);
        var capture = ArgumentCaptor.forClass(CardActionRequest.class);
        verify(requests).save(capture.capture());
        when(requests.findLockedById(result.getTraceId())).thenReturn(Optional.of(capture.getValue()));
        result.setStatus(CardActionStatus.REJECTED);
        service.complete(result);
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
        verify(cards, never()).save(any());
    }

    @Test void differentOwnerAndConcurrentActionAreRejected() {
        assertThatThrownBy(() -> service.request("card", CardAction.EXTENDING, null))
                .hasMessageContaining("403");
        when(requests.existsByCardIdAndStatus("card", CardActionStatus.PENDING)).thenReturn(true);
        assertThatThrownBy(() -> service.request("card", CardAction.EXTENDING, null))
                .hasMessageContaining("409");
        verify(requests, never()).save(any());
    }

    private static Stream<Arguments> cardTypesAndActions() {
        return Stream.of(CardType.values()).flatMap(type ->
                Stream.of(CardAction.values()).map(action -> Arguments.of(type, action)));
    }
}
