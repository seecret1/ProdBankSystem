package com.github.seecret1.cardservice.mapper;

import com.github.seecret1.cardservice.config.custom.DateExpiryProperties;
import com.github.seecret1.cardservice.dto.order.CardReceivingMethod;
import com.github.seecret1.cardservice.dto.order.message.OrderCardDto;
import com.github.seecret1.cardservice.dto.order.message.OrderDto;
import com.github.seecret1.cardservice.dto.request.CardRequest;
import com.github.seecret1.cardservice.dto.response.CardResponse;
import com.github.seecret1.cardservice.entity.Card;
import com.github.seecret1.cardservice.entity.enums.CardStatus;
import com.github.seecret1.cardservice.entity.enums.CardType;
import com.github.seecret1.cardservice.entity.enums.PaymentSystem;
import com.github.seecret1.cardservice.utils.CardHashUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("CardMapper Unit Tests")
class CardMapperTest {

    private static final String USER_ID = "user-id";
    private static final String CARD_NUMBER = "2200000000000018";

    private CardMapper cardMapper;
    private Card card;
    private CardRequest cardRequest;

    @BeforeEach
    void setUp() {
        DateExpiryProperties dateExpiryProperties = mock(DateExpiryProperties.class);
        when(dateExpiryProperties.getExpiryLimit(CardType.DEBIT)).thenReturn(5);
        cardMapper = new CardMapper(dateExpiryProperties);

        card = new Card();
        card.setId("test-id");
        card.setNumber(CARD_NUMBER);
        card.setNumberHash(CardHashUtils.hash(CARD_NUMBER));
        card.setType(CardType.DEBIT);
        card.setPaymentSystem(PaymentSystem.MIR);
        card.setStatus(CardStatus.PENDING);
        card.setDateActivation(LocalDate.now());
        card.setDateExpiry(LocalDate.now().plusYears(5));
        card.setUserId(USER_ID);
        card.setDeleted(false);

        cardRequest = request(new BigDecimal("1000.00"), "Test comment");
    }

    @Test
    void shouldConvertCardToMaskedResponse() {
        CardResponse response = cardMapper.toDtoResponse(card);

        assertThat(response.number()).isEqualTo("**** **** **** 0018");
        assertThat(response.type()).isEqualTo(CardType.DEBIT);
        assertThat(response.paymentSystem()).isEqualTo(PaymentSystem.MIR);
        assertThat(response.status()).isEqualTo(CardStatus.PENDING);
        assertThat(response.userId()).isEqualTo(USER_ID);
    }

    @Test
    void shouldConvertCardToUnmaskedOwnCardResponse() {
        CardResponse response = cardMapper.toYourDtoResponse(card);

        assertThat(response.number()).isEqualTo(CARD_NUMBER);
        assertThat(response.paymentSystem()).isEqualTo(PaymentSystem.MIR);
    }

    @Test
    void shouldHandleNullCardNumber() {
        card.setNumber(null);

        assertThat(cardMapper.toDtoResponse(card).number()).isNull();
    }

    @Test
    void shouldConvertCardLists() {
        Card secondCard = new Card();
        secondCard.setNumber("2200000000000026");
        secondCard.setType(CardType.CREDIT);
        secondCard.setPaymentSystem(PaymentSystem.MIR);

        assertThat(cardMapper.toDtoResponseList(List.of(card, secondCard)))
                .extracting(CardResponse::number)
                .containsExactly("**** **** **** 0018", "**** **** **** 0026");
        assertThat(cardMapper.toYourDtoResponseList(List.of(card, secondCard)))
                .extracting(CardResponse::number)
                .containsExactly(CARD_NUMBER, "2200000000000026");
        assertThat(cardMapper.toDtoResponseList(List.of())).isEmpty();
    }

    @Test
    void shouldConvertRequestToEntity() {
        LocalDate today = LocalDate.now();

        Card result = cardMapper.toEntity(cardRequest, CARD_NUMBER, USER_ID);

        assertThat(result.getNumber()).isEqualTo(CARD_NUMBER);
        assertThat(result.getNumberHash()).isEqualTo(CardHashUtils.hash(CARD_NUMBER));
        assertThat(result.getType()).isEqualTo(CardType.DEBIT);
        assertThat(result.getPaymentSystem()).isEqualTo(PaymentSystem.MIR);
        assertThat(result.getStatus()).isEqualTo(CardStatus.PENDING);
        assertThat(result.getDateActivation()).isEqualTo(today);
        assertThat(result.getDateExpiry()).isEqualTo(today.plusYears(5));
        assertThat(result.getUserId()).isEqualTo(USER_ID);
        assertThat(result.getDeleted()).isFalse();
    }

    @Test
    void shouldConvertCardToOrderDto() {
        OrderCardDto dto = cardMapper.toOrderCardDto(card, cardRequest, USER_ID);

        assertThat(dto.getTraceId()).isNotBlank();
        assertThat(dto.getUserId()).isEqualTo(USER_ID);
        assertThat(dto.getOrderType()).isEqualTo(OrderDto.OrderType.CARD);
        assertThat(dto.getCardId()).isEqualTo(card.getId());
        assertThat(dto.getCardType()).isEqualTo(CardType.DEBIT);
        assertThat(dto.getCardReceivingMethod()).isEqualTo(CardReceivingMethod.OFFICE);
        assertThat(dto.getCurrency()).isEqualTo("RUB");
        assertThat(dto.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(dto.getComment()).isEqualTo("Test comment");
        assertThat(dto.getCreatedAt()).isNotNull();
    }

    @Test
    void shouldGenerateUniqueTraceId() {
        OrderCardDto first = cardMapper.toOrderCardDto(card, cardRequest, USER_ID);
        OrderCardDto second = cardMapper.toOrderCardDto(card, cardRequest, USER_ID);

        assertThat(first.getTraceId()).isNotEqualTo(second.getTraceId());
    }

    private CardRequest request(BigDecimal balance, String comment) {
        return new CardRequest(
                CardType.DEBIT,
                PaymentSystem.MIR,
                "RUB",
                balance,
                CardReceivingMethod.OFFICE,
                null,
                comment
        );
    }
}
