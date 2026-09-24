package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.OrderCredit;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.kafka.producer.*;
import com.github.seecret1.order_service.mapper.*;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.impl.OrderBaseMessageServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderInvoiceRoutingTest {
    private final OrderInnerRequestKafkaProducerService inner = mock(OrderInnerRequestKafkaProducerService.class);
    private final OrderInvoiceRequestKafkaProducerService invoices = mock(OrderInvoiceRequestKafkaProducerService.class);
    private final OrderMessageKafkaProducerService responses = mock(OrderMessageKafkaProducerService.class);
    private final OrderService orders = mock(OrderService.class);
    private final OrderCardRepository cards = mock(OrderCardRepository.class);
    private final OrderCreditRepository credits = mock(OrderCreditRepository.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final OrderBaseMessageServiceImpl service = new OrderBaseMessageServiceImpl(inner, invoices, responses,
            properties, orders, cards, credits, new OrderCardManualMapper(mock(AddressManualMapper.class)), new OrderCreditManualMapper());

    private OrderCredit credit() {
        var credit = OrderCredit.builder().id("order").traceId("trace").userId("user")
                .creditId("credit").creditType(CreditType.CASH_LOAN).currency("RUB")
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
        var capture = ArgumentCaptor.forClass(OrderInvoiceDto.class);
        verify(invoices).sendWithWaitToInvoiceTopic(capture.capture());
        var request = capture.getValue();
        assertThat(request.getProductId()).isEqualTo("credit");
        assertThat(request.getProductType()).isEqualTo("CASH_LOAN");
        assertThat(request.getOrderType()).isEqualTo(OrderType.CREDIT);
        assertThat(request.getBalance()).isEqualByComparingTo("100000");
        request.validate();
        verifyNoInteractions(cards, inner);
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
        verifyNoInteractions(invoices, inner, cards);
    }

    @Test
    void cardResponseSavesInvoiceAndReturnsRealCardId() {
        properties.setCardsTopic("cards");
        var order = OrderCard.builder().id("order").traceId("trace").cardId("card").status(OrderStatus.PENDING).build();
        when(orders.findCardById("order")).thenReturn(order);
        var response = response(MessageAuthor.CARD);
        service.processingResponseInService(response);
        assertThat(order.getInvoiceId()).isEqualTo("invoice");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        assertThat(response.getProductId()).isEqualTo("card");
        verify(cards).save(order);
        verify(responses).sendWithWait("cards", response);
        verifyNoInteractions(credits);
    }
}
