package com.github.seecret1.order_service.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.entity.*;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.mapper.OrderCardActionManualMapper;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.impl.OrderUpdateCardServiceImpl;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import java.time.*;
import java.util.*;
import java.util.stream.Stream;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardActionWorkflowTest {
    @ParameterizedTest @EnumSource(CardAction.class)
    void invoiceActionRetainsStringJsonContract(CardAction action) throws Exception {
        var dto = service.saveOrder(request(action));
        var jsonMapper = new ObjectMapper().findAndRegisterModules();
        String json = jsonMapper.writeValueAsString(dto);
        assertThat(jsonMapper.readTree(json).get("action").asText()).isEqualTo(action.name());
        var restored = jsonMapper.readValue(json,
                com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto.class);
        assertThat(restored.getAction()).isEqualTo(action);
        assertThatCode(restored::validateAction).doesNotThrowAnyException();
    }

    @Test void invoiceActionAndExtensionDateAreRequired() {
        var dto = service.saveOrder(request(CardAction.EXTENDING));
        dto.setDateExpiry(null);
        assertThatThrownBy(dto::validateAction).isInstanceOf(RuntimeException.class);
        dto.setAction(null);
        assertThatThrownBy(dto::validateAction).isInstanceOf(RuntimeException.class);
    }

    private final OrderCardRepository orders = mock(OrderCardRepository.class);
    private final OrderCardActionRepository actions = mock(OrderCardActionRepository.class);
    private final OrderCardActionManualMapper mapper = new OrderCardActionManualMapper();
    private final OrderUpdateCardServiceImpl service = new OrderUpdateCardServiceImpl(orders, actions, mapper, new ObjectMapper());
    private OrderCard order;
    private OrderCardAction stored;

    @BeforeEach void setup() {
        order = OrderCard.builder().id("creation-order").traceId("creation-trace").cardId("card").invoiceId("invoice")
                .userId("owner").cardType(CardType.CREDIT).status(OrderStatus.SUCCESS).deleted(false).build();
        when(orders.findByCardIdForUpdate("card")).thenReturn(Optional.of(order));
        when(actions.save(any())).thenAnswer(call -> {
            stored = call.getArgument(0);
            when(actions.findLockedById("operation")).thenReturn(Optional.of(stored));
            when(actions.findById("operation")).thenReturn(Optional.of(stored));
            return stored;
        });
    }

    private OrderUpdateCardDto request(CardAction action) {
        var request = new OrderUpdateCardDto();
        request.setTraceId("operation");
        request.setOrderType(OrderType.CARD);
        request.setUserId("owner");
        request.setCardId("card");
        request.setCardType(CardType.CREDIT);
        request.setInvoiceId("invoice");
        request.setAction(action);
        request.setDateExpiry(action == CardAction.EXTENDING ? LocalDate.now().plusYears(3) : null);
        return request;
    }

    private BaseMessage response(Object data) {
        return BaseMessage.builder().orderId("operation").traceId("operation").productId("card")
                .userId("owner").status(OrderStatus.SUCCESS).data(data).build();
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("cardTypesAndActions")
    void createsSeparateOperationAndChoosesCheckOnlyForExtension(CardType type, CardAction action) {
        order.setCardType(type);
        var request = request(action);
        request.setCardType(type);
        var invoice = service.saveOrder(request);
        assertThat(stored.getOrderId()).isEqualTo("creation-order");
        assertThat(stored.getStage()).isEqualTo(action == CardAction.EXTENDING
                ? CardActionStage.CHECKING : CardActionStage.INVOICE_PENDING);
        assertThat(invoice.getOrderId()).isEqualTo("operation");
        assertThat(invoice.getInvoiceId()).isEqualTo("invoice");
        assertThat(invoice.getInvoiceType()).isEqualTo(InvoiceType.valueOf(type.name()));
        assertThat(invoice.getAction()).isEqualTo(action);
        assertThatCode(invoice::validateAction).doesNotThrowAnyException();
        assertThat(order.getTraceId()).isEqualTo("creation-trace");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        verify(orders, never()).save(any());
    }

    @Test void duplicateRequestDoesNotCreateAnotherOperation() {
        service.saveOrder(request(CardAction.EXTENDING));
        service.saveOrder(request(CardAction.EXTENDING));
        verify(actions, times(1)).save(any());
    }

    @Test void processingErrorIsSavedAndRetryResumesSameAction() {
        var request = request(CardAction.EXTENDING);
        service.saveOrder(request);
        service.processingError(request, new IllegalStateException("Kafka unavailable"));
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.ERROR);
        assertThat(stored.getMessage()).isEqualTo("Kafka unavailable");
        assertThat(stored.getStage()).isEqualTo(CardActionStage.CHECKING);
        service.saveOrder(request);
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.PENDING);
        assertThat(stored.getId()).isEqualTo("operation");
    }

    @Test void lateFailureCannotOverwriteFinalDecision() {
        var request = request(CardAction.EXTENDING);
        service.saveOrder(request);
        service.checked(response(List.of()));
        service.invoiceCompleted(response(null));
        service.processingError(request, new IllegalStateException("late duplicate"));
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.SUCCESS);
        assertThat(stored.getStage()).isEqualTo(CardActionStage.CARD_PENDING);
    }

    @Test void activeNonNegativeInvoicesAllowExtension() {
        service.saveOrder(request(CardAction.EXTENDING));
        service.checked(response(List.of(Map.of("status", "ACTIVE", "balance", 0, "deleted", false))));
        assertThat(stored.getStage()).isEqualTo(CardActionStage.INVOICE_PENDING);
    }

    @ParameterizedTest @EnumSource(CardType.class)
    void fullInvoiceResponseContractSupportsProductType(CardType type) throws Exception {
        var jsonMapper = new ObjectMapper();
        var payload = Map.of("id", "invoice", "cardId", "product", "productType", type.name(),
                "invoiceNumber", "123", "currency", "RUB", "status", "ACTIVE", "balance", 0, "deleted", false);
        var dto = jsonMapper.readValue(jsonMapper.writeValueAsString(payload),
                com.github.seecret1.order_service.dto.invoice.InvoiceResponse.class);
        assertThat(dto.cardType()).isEqualTo(type);
        service.saveOrder(request(CardAction.EXTENDING));
        service.checked(response(List.of(payload)));
        assertThat(stored.getStage()).isEqualTo(CardActionStage.INVOICE_PENDING);
    }

    @Test void restrictedInvoiceRejectsWithoutChangingOriginalOrder() {
        service.saveOrder(request(CardAction.EXTENDING));
        service.checked(response(List.of(Map.of("status", "FREEZE", "balance", 0, "deleted", false))));
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.REJECTED);
        assertThat(stored.getStage()).isEqualTo(CardActionStage.CARD_PENDING);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"ACTIVE,-1,false", "ACTIVE,0,true", "BLOCKED,10,false"})
    void deletedNegativeOrBlockedAccountPreventsExtension(String status, int balance, boolean deleted) {
        service.saveOrder(request(CardAction.EXTENDING));
        service.checked(response(List.of(Map.of("status", status, "balance", balance, "deleted", deleted))));
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.REJECTED);
        assertThat(stored.getStage()).isEqualTo(CardActionStage.CARD_PENDING);
    }

    @Test void successIsFinalOnlyAfterCardAcknowledgementAndIgnoresLateCheck() {
        service.saveOrder(request(CardAction.EXTENDING));
        service.checked(response(List.of()));
        service.invoiceCompleted(response(null));
        assertThat(stored.getStage()).isEqualTo(CardActionStage.CARD_PENDING);
        service.checked(response(List.of(Map.of("status", "BLOCKED", "balance", 0, "deleted", false))));
        assertThat(stored.getStatus()).isEqualTo(CardActionStatus.SUCCESS);
        service.cardCompleted(mapper.toCard(stored));
        assertThat(stored.getStage()).isEqualTo(CardActionStage.DONE);
    }

    @Test void foreignInvoiceAndOwnerAreRejectedBeforeCreatingOperation() {
        var request = request(CardAction.EXTENDING);
        request.setInvoiceId("foreign-invoice");
        assertThatThrownBy(() -> service.saveOrder(request)).isInstanceOf(IllegalArgumentException.class);
        verify(actions, never()).save(any());
    }

    private static Stream<Arguments> cardTypesAndActions() {
        return Stream.of(CardType.values()).flatMap(type ->
                Stream.of(CardAction.values()).map(action -> Arguments.of(type, action)));
    }
}
