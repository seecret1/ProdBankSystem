package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.OrderCardDto;
import com.github.seecret1.order_service.dto.credit.OrderCreditDto;
import com.github.seecret1.order_service.dto.invoice.InvoiceResponse;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.*;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.kafka.producer.*;
import com.github.seecret1.order_service.mapper.*;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.impl.AddressServiceImpl;
import com.github.seecret1.order_service.service.impl.OrderBaseMessageServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CreditCardRoutingTest {
    private final OrderInnerRequestKafkaProducerService<OrderCardDto> cards = mock(OrderInnerRequestKafkaProducerService.class);
    private final OrderInnerRequestKafkaProducerService<OrderCreditDto> credits = mock(OrderInnerRequestKafkaProducerService.class);
    private final OrderMessageKafkaProducerService messages = mock(OrderMessageKafkaProducerService.class);
    private final OrderService orders = mock(OrderService.class);
    private final OrderCardRepository cardRepository = mock(OrderCardRepository.class);
    private final OrderCreditRepository creditRepository = mock(OrderCreditRepository.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final OrderBaseMessageServiceImpl service = new OrderBaseMessageServiceImpl(cards, credits, messages,
            properties, orders, cardRepository, creditRepository,
            new OrderCardManualMapper(mock(AddressManualMapper.class), mock(AddressServiceImpl.class)), new OrderCreditManualMapper());

    private BaseMessage message(OrderType type) {
        properties.setCardsTopic("cards");
        properties.setCreditsTopic("credits");
        return BaseMessage.builder().author(MessageAuthor.CREDIT).orderType(type).orderId("order")
                .traceId("trace").productId("invoice").status(OrderStatus.SUCCESS).build();
    }

    @ParameterizedTest
    @EnumSource(value = OrderType.class, names = {"CARD", "CREDIT"})
    void invoiceCheckContinuesOriginalOrder(OrderType type) {
        if (type == OrderType.CARD) {
            when(cardRepository.findById("order")).thenReturn(Optional.of(OrderCard.builder()
                    .id("order").cardId("card").cardType(CardType.CREDIT).build()));
        } else {
            when(creditRepository.findById("order")).thenReturn(Optional.of(OrderCredit.builder()
                    .id("order").creditId("credit").creditType(CreditType.CASH).build()));
        }
        service.processingInvoice(message(type), List.of());
        if (type == OrderType.CARD) {
            verify(cards).sendWithWait(argThat(dto -> dto.getCardId().equals("card")));
            verifyNoInteractions(credits, creditRepository);
        } else {
            verify(credits).sendWithWait(argThat(dto -> dto.getCreditId().equals("credit")));
            verifyNoInteractions(cards, cardRepository);
        }
    }

    @ParameterizedTest
    @EnumSource(value = OrderType.class, names = {"CARD", "CREDIT"})
    void createdInvoiceIsAttachedToOriginalProduct(OrderType type) {
        var message = message(type);
        if (type == OrderType.CARD) {
            var order = OrderCard.builder().id("order").traceId("trace").cardId("card").build();
            when(orders.findCardById("order")).thenReturn(order);
            service.processingResponseInService(message);
            assertThat(order.getInvoiceId()).isEqualTo("invoice");
            verify(messages).sendWithWait(eq("cards"), argThat(dto -> dto.getProductId().equals("card")));
            verifyNoInteractions(creditRepository);
        } else {
            var order = OrderCredit.builder().id("order").traceId("trace").creditId("credit").build();
            when(orders.findCreditById("order")).thenReturn(order);
            service.processingResponseInService(message);
            assertThat(order.getInvoiceId()).isEqualTo("invoice");
            verify(messages).sendWithWait(eq("credits"), argThat(dto -> dto.getProductId().equals("credit")));
            verifyNoInteractions(cardRepository);
        }
    }

    @ParameterizedTest
    @EnumSource(value = OrderType.class, names = {"CARD", "CREDIT"})
    void rejectedInvoiceUsesOriginalProductTopic(OrderType type) {
        service.processingInvoice(message(type), List.of(new InvoiceResponse("invoice", "product",
                CardType.CREDIT, "number", "RUB", InvoiceStatus.ACTIVE, BigDecimal.ZERO, true)));
        verify(messages).sendWithWait(eq(type == OrderType.CARD ? "cards" : "credits"),
                argThat(dto -> dto.getStatus() == OrderStatus.REJECTED));
        verifyNoInteractions(cards, credits);
    }

    @Test
    void legacyLoanResponseStillUsesCreditOrder() {
        var order = OrderCredit.builder().id("order").traceId("trace").creditId("credit").build();
        when(orders.findCreditById("order")).thenReturn(order);
        service.processingResponseInService(message(null));
        assertThat(order.getInvoiceId()).isEqualTo("invoice");
        verify(messages).sendWithWait(eq("credits"), any());
        verifyNoInteractions(cardRepository);
    }

    @Test
    void cardNeedsNoLoanAmountButLoanStillRequiresPositiveAmount() {
        var request = OrderInvoiceDto.builder().invoiceType(InvoiceType.CREDIT).orderType(OrderType.CARD)
                .traceId("trace").userId("user").productId("card").productType("CREDIT")
                .balance(BigDecimal.ZERO).build();
        assertThatCode(request::validate).doesNotThrowAnyException();
        request.setOrderType(OrderType.CREDIT);
        assertThatThrownBy(request::validate).isInstanceOf(RuntimeException.class);
        request.setCreditLimit(BigDecimal.ZERO);
        assertThatThrownBy(request::validate).isInstanceOf(RuntimeException.class);
        request.setCreditLimit(BigDecimal.TEN);
        assertThatCode(request::validate).doesNotThrowAnyException();
    }
}
