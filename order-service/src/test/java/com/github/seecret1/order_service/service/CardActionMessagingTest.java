package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.entity.OrderCardAction;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.kafka.CardActionMessaging;
import com.github.seecret1.order_service.mapper.OrderCardActionManualMapper;
import com.github.seecret1.order_service.service.impl.OrderUpdateCardServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.concurrent.CompletableFuture;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class CardActionMessagingTest {
    private final OrderUpdateCardServiceImpl service = mock(OrderUpdateCardServiceImpl.class);
    private final KafkaTemplate<String, OrderInvoiceDto> invoices = mock(KafkaTemplate.class);
    private final KafkaTemplate<String, OrderUpdateCardDto> cards = mock(KafkaTemplate.class);
    private final CardActionMessaging messaging = new CardActionMessaging(
            new com.github.seecret1.order_service.config.kafka.properties.KafkaProperties(), new OrderCardActionManualMapper(),
            service, invoices, cards);

    private OrderCardAction action(CardActionStage stage) {
        ReflectionTestUtils.setField(messaging, "checkTopic", "request-invoices");
        ReflectionTestUtils.setField(messaging, "invoiceTopic", "invoice-actions");
        ReflectionTestUtils.setField(messaging, "cardTopic", "card-action-results");
        return OrderCardAction.builder().id("operation").cardId("card").invoiceId("invoice").userId("owner")
                .cardType("CREDIT").action(CardAction.EXTENDING).stage(stage).status(CardActionStatus.SUCCESS).build();
    }

    @ParameterizedTest @EnumSource(value = CardActionStage.class, names = {"CHECKING", "INVOICE_PENDING"})
    void sendsCheckAndMutationToDifferentTopicsWithCardKey(CardActionStage stage) {
        var action = action(stage);
        when(service.findAction("operation")).thenReturn(action);
        when(invoices.send(anyString(), anyString(), any(OrderInvoiceDto.class))).thenReturn(CompletableFuture.completedFuture(null));
        messaging.sendCurrent("operation");
        verify(invoices).send(eq(stage == CardActionStage.CHECKING ? "request-invoices" : "invoice-actions"), eq("card"),
                argThat(dto -> dto.getInvoiceId().equals("invoice") && dto.getOrderId().equals("operation")));
        verifyNoInteractions(cards);
    }

    @Test void rejectedExtensionGoesToCardWithoutInvoiceMutation() {
        var action = action(CardActionStage.CARD_PENDING);
        action.setStatus(CardActionStatus.REJECTED);
        when(service.findAction("operation")).thenReturn(action);
        when(cards.send(anyString(), anyString(), any(OrderUpdateCardDto.class))).thenReturn(CompletableFuture.completedFuture(null));
        messaging.sendCurrent("operation");
        verify(cards).send(eq("card-action-results"), eq("card"), argThat(dto -> dto.getStatus() == CardActionStatus.REJECTED));
        verifyNoInteractions(invoices);
    }

    @Test void failedPublishLeavesPersistedStageAvailableForRetry() {
        var action = action(CardActionStage.INVOICE_PENDING);
        when(service.findAction("operation")).thenReturn(action);
        when(invoices.send(anyString(), anyString(), any(OrderInvoiceDto.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")))
                .thenReturn(CompletableFuture.completedFuture(null));
        assertThatThrownBy(() -> messaging.sendCurrent("operation")).isInstanceOf(IllegalStateException.class);
        messaging.sendCurrent("operation");
        verify(invoices, times(2)).send(eq("invoice-actions"), eq("card"), any(OrderInvoiceDto.class));
        assertThat(action.getStage()).isEqualTo(CardActionStage.INVOICE_PENDING);
    }

    @Test void invoiceResponsePublishesResultAfterCommittedTransitionAndRetriesPublication() {
        var action = action(CardActionStage.INVOICE_PENDING);
        var response = com.github.seecret1.order_service.dto.BaseMessage.builder().orderId("operation").build();
        doAnswer(call -> { action.setStage(CardActionStage.CARD_PENDING); return null; }).when(service).invoiceCompleted(response);
        when(service.findAction("operation")).thenReturn(action);
        when(cards.send(anyString(), anyString(), any(OrderUpdateCardDto.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")))
                .thenReturn(CompletableFuture.completedFuture(null));
        assertThatThrownBy(() -> messaging.invoiceCompleted(response)).isInstanceOf(IllegalStateException.class);
        messaging.invoiceCompleted(response);
        verify(cards, times(2)).send(eq("card-action-results"), eq("card"), any(OrderUpdateCardDto.class));
        verifyNoInteractions(invoices);
    }

    @Test void checkedResponseImmediatelySendsInvoiceCommand() {
        var action = action(CardActionStage.INVOICE_PENDING);
        var response = com.github.seecret1.order_service.dto.BaseMessage.builder().orderId("operation").build();
        when(service.findAction("operation")).thenReturn(action);
        when(invoices.send(anyString(), anyString(), any(OrderInvoiceDto.class))).thenReturn(CompletableFuture.completedFuture(null));
        messaging.checked(response);
        var ordered = inOrder(service, invoices);
        ordered.verify(service).checked(response);
        ordered.verify(service).findAction("operation");
        ordered.verify(invoices).send(eq("invoice-actions"), eq("card"), any(OrderInvoiceDto.class));
    }

    @Test void completedActionIsNotPublishedAgain() {
        when(service.findAction("operation")).thenReturn(action(CardActionStage.DONE));
        messaging.sendCurrent("operation");
        verifyNoInteractions(invoices, cards);
    }
}
