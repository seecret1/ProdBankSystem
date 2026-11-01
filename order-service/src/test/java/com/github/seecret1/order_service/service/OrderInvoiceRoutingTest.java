package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.kafka.producer.*;
import com.github.seecret1.order_service.mapper.*;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.impl.AddressServiceImpl;
import com.github.seecret1.order_service.service.impl.OrderBaseMessageServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderInvoiceRoutingTest {
    private final OrderInnerRequestKafkaProducerService<com.github.seecret1.order_service.dto.card.OrderCardDto> cardInner = mock(OrderInnerRequestKafkaProducerService.class);
    private final OrderInnerRequestKafkaProducerService<com.github.seecret1.order_service.dto.credit.OrderCreditDto> creditInner = mock(OrderInnerRequestKafkaProducerService.class);
    private final OrderInvoiceRequestKafkaProducerService invoices = mock(OrderInvoiceRequestKafkaProducerService.class);
    private final OrderMessageKafkaProducerService responses = mock(OrderMessageKafkaProducerService.class);
    private final OrderService orders = mock(OrderService.class);
    private final OrderCardRepository cards = mock(OrderCardRepository.class);
    private final OrderCreditRepository credits = mock(OrderCreditRepository.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final OrderBaseMessageServiceImpl service = new OrderBaseMessageServiceImpl(cardInner, creditInner, responses,
            properties, orders, cards, credits, new OrderCardManualMapper(mock(AddressManualMapper.class), mock(AddressServiceImpl.class)), new OrderCreditManualMapper());

    private OrderCredit credit() {
        var credit = OrderCredit.builder().id("order").traceId("trace").userId("user")
                .creditId("credit").creditType(CreditType.CASH).creditLimit(new BigDecimal("100000")).currency("RUB")
                .balance(new BigDecimal("100000")).status(OrderStatus.PENDING).build();
        when(orders.findCreditById("order")).thenReturn(credit);
        return credit;
    }

    private BaseMessage response(MessageAuthor author) {
        return BaseMessage.builder().author(author).orderId("order").traceId("trace").userId("user")
                .productId("invoice").status(OrderStatus.SUCCESS).build();
    }

    @Test
    void loanInvoiceCheckContinuesUsingCreditNotCardOrder() {
        credit();
        service.processingInvoice(response(MessageAuthor.CREDIT), List.of());
        var capture = ArgumentCaptor.forClass(com.github.seecret1.order_service.dto.credit.OrderCreditDto.class);
        verify(creditInner).sendWithWait(capture.capture());
        var request = capture.getValue();
        assertThat(request.getCreditId()).isEqualTo("credit");
        assertThat(request.getCreditType()).isEqualTo(CreditType.CASH);
        assertThat(request.getOrderType()).isEqualTo(OrderType.CREDIT);
        assertThat(request.getBalance()).isEqualByComparingTo("100000");
        assertThat(request.getCreditLimit()).isEqualByComparingTo("100000");
        request.validate();
        verifyNoInteractions(cards, cardInner, invoices);
    }

    @Test
    void loanResponseSavesInvoiceAndReturnsRealCreditId() {
        properties.setCreditsTopic("credits");
        var order = credit();
        var response = response(MessageAuthor.CREDIT);
        service.processingResponseInService(response);
        assertThat(order.getInvoiceId()).isEqualTo("invoice");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(response.getProductId()).isEqualTo("credit");
        verify(credits).save(order);
        verify(responses).sendWithWait("credits", response);
        verifyNoInteractions(cards);
    }

    @Test
    void existingLoanInvoiceRejectsDuplicateOrder() {
        properties.setCreditsTopic("credits");
        var order = credit();
        var message = response(MessageAuthor.CREDIT);
        var existing = new com.github.seecret1.order_service.dto.invoice.InvoiceResponse(
                "invoice", null, null, "N1", "RUB", InvoiceStatus.ACTIVE, BigDecimal.ZERO, false);

        service.processingInvoice(message, List.of(existing));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(message.getStatus()).isEqualTo(OrderStatus.REJECTED);
        verify(credits).save(order);
        verify(responses).sendWithWait("credits", message);
        verifyNoInteractions(invoices, cardInner, creditInner, cards);
    }

    @Test
    void cardResponseSavesInvoiceAndReturnsRealCardId() {
        properties.setCardsTopic("cards");
        var order = OrderCard.builder().id("order").traceId("trace").cardId("card").status(OrderStatus.PENDING).build();
        when(cards.findByIdForUpdate("order")).thenReturn(java.util.Optional.of(order));
        var response = response(MessageAuthor.DEBIT);
        service.processingResponseInService(response);
        assertThat(order.getInvoiceId()).isEqualTo("invoice");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(response.getProductId()).isEqualTo("card");
        verify(cards).save(order);
        verify(responses).sendWithWait("cards", response);
        verifyNoInteractions(credits);
    }

    @Test
    void cardDebtRejectsOrderBeforeDelivery() {
        var invoice = new com.github.seecret1.order_service.dto.invoice.InvoiceResponse(
                "invoice", null, null, "N1", "RUB", InvoiceStatus.ACTIVE, new BigDecimal("-1"), false);
        assertCardCheckRejected(response(MessageAuthor.DEBIT), List.of(invoice));
    }

    @Test
    void cardRejectedCheckWithEmptyInvoicesDoesNotContinue() {
        var message = response(MessageAuthor.DEBIT);
        message.setStatus(OrderStatus.REJECTED);
        message.setMessage("Check rejected");
        assertCardCheckRejected(message, List.of());
    }

    private void assertCardCheckRejected(BaseMessage message,
            List<com.github.seecret1.order_service.dto.invoice.InvoiceResponse> checkedInvoices) {
        properties.setCardsTopic("cards");
        var order = OrderCard.builder().id("order").traceId("trace").cardId("card")
                .status(OrderStatus.PENDING).build();
        when(cards.findByIdForUpdate("order")).thenReturn(java.util.Optional.of(order));

        service.processingInvoice(message, checkedInvoices);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getOrderDelivery()).isNull();
        verify(cards).save(order);
        var result = ArgumentCaptor.forClass(BaseMessage.class);
        verify(responses).sendWithWait(eq("cards"), result.capture());
        assertThat(result.getValue().getProductId()).isEqualTo("card");
        assertThat(result.getValue().getStatus()).isEqualTo(OrderStatus.REJECTED);
        verifyNoInteractions(cardInner, creditInner, invoices);
    }
}
