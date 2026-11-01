package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.config.kafka.properties.KafkaProperties;
import com.github.seecret1.order_service.dto.BaseMessage;
import com.github.seecret1.order_service.entity.OrderCard;
import com.github.seecret1.order_service.entity.OrderDelivery;
import com.github.seecret1.order_service.entity.enums.*;
import com.github.seecret1.order_service.kafka.producer.*;
import com.github.seecret1.order_service.mapper.*;
import com.github.seecret1.order_service.repository.*;
import com.github.seecret1.order_service.service.impl.*;
import com.github.seecret1.order_service.service.processed.impl.DeliveryResultProcessedImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeliveryResultTest {
    private final OrderCardRepository orders = mock(OrderCardRepository.class);
    private final OrderInvoiceRequestKafkaProducerService invoices = mock(OrderInvoiceRequestKafkaProducerService.class);
    private final OrderMessageKafkaProducerService cards = mock(OrderMessageKafkaProducerService.class);
    private final KafkaProperties properties = new KafkaProperties();
    private final OrderCardManualMapper mapper = new OrderCardManualMapper(mock(AddressManualMapper.class), mock(AddressServiceImpl.class));
    private final DeliveryResultService service = new DeliveryResultService(orders, mapper, invoices, cards, properties);
    private final DeliveryResultProcessedImpl processed = new DeliveryResultProcessedImpl(service);
    private final OrderBaseMessageServiceImpl invoiceResponses = new OrderBaseMessageServiceImpl(
            mock(OrderInnerRequestKafkaProducerService.class), mock(OrderInnerRequestKafkaProducerService.class),
            cards, properties, mock(OrderService.class), orders, mock(OrderCreditRepository.class), mapper, new OrderCreditManualMapper());

    private OrderCard order(CardReceivingMethod method) {
        properties.setCardsTopic("cards");
        var order = OrderCard.builder().id("order").traceId("trace").userId("user").cardId("card")
                .status(OrderStatus.PENDING).cardType(CardType.DEBIT_PERSONAL).cardReceivingMethod(method)
                .orderDelivery(new OrderDelivery()).build();
        when(orders.findByIdForUpdate("order")).thenReturn(Optional.of(order));
        return order;
    }

    private BaseMessage result(boolean assigned) {
        return BaseMessage.builder().traceId("trace").orderId("order").userId("user").productId("delivery")
                .status(assigned ? OrderStatus.SUCCESS : OrderStatus.REJECTED)
                .message("Delivery result").build();
    }

    private BaseMessage activeDeliveryRejection() {
        return BaseMessage.builder().traceId("trace").orderId("order").userId("user")
                .status(OrderStatus.REJECTED)
                .message("User already has an active delivery").build();
    }

    private BaseMessage invoice() {
        return BaseMessage.builder().traceId("trace").orderId("order").userId("user").productId("invoice")
                .orderType(OrderType.CARD).status(OrderStatus.SUCCESS).build();
    }

    @ParameterizedTest
    @EnumSource(value = CardReceivingMethod.class, names = {"OFFICE", "DELIVERY_COURIER"})
    void noCourierRejectsOrderWithoutInvoiceOrActivation(CardReceivingMethod method) {
        var order = order(method);
        processed.processDelivery(result(false));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getOrderDelivery().getResultStatus()).isEqualTo("REJECTED");
        verifyNoInteractions(invoices);
        verify(cards).sendWithWait(eq("cards"), argThat(m -> m.getStatus() == OrderStatus.REJECTED && m.getProductId().equals("card")));
        clearInvocations(cards);
        invoiceResponses.processingResponseInService(invoice());
        verifyNoInteractions(cards);
        assertThat(order.getInvoiceId()).isNull();
    }

    @Test
    void activeDeliveryRejectionRejectsOrderWithoutInvoice() {
        var order = order(CardReceivingMethod.DELIVERY_COURIER);

        processed.processDelivery(activeDeliveryRejection());

        assertThat(order.getStatus()).isEqualTo(OrderStatus.REJECTED);
        assertThat(order.getOrderDelivery().getResultStatus()).isEqualTo("REJECTED");
        verifyNoInteractions(invoices);
        verify(cards).sendWithWait(eq("cards"), argThat(m ->
                m.getStatus() == OrderStatus.REJECTED
                        && m.getMessage().contains("active delivery")
        ));
    }

    @ParameterizedTest
    @EnumSource(value = CardReceivingMethod.class, names = {"OFFICE", "DELIVERY_COURIER"})
    void assignedDeliveryRequestsInvoiceAndOnlyInvoiceSuccessActivatesCard(CardReceivingMethod method) {
        var order = order(method);
        processed.processDelivery(result(true));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        verifyNoInteractions(cards);
        verify(invoices).sendWithWaitToInvoiceTopic(argThat(dto -> dto.getOrderId().equals("order")));
        invoiceResponses.processingResponseInService(invoice());
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SUCCESS);
        verify(cards).sendWithWait(eq("cards"), argThat(m -> m.getStatus() == OrderStatus.SUCCESS));
    }

    @Test
    void duplicateAssignmentDoesNotCreateSecondInvoice() {
        order(CardReceivingMethod.OFFICE);
        processed.processDelivery(result(true));
        processed.processDelivery(result(true));
        verify(invoices, times(1)).sendWithWaitToInvoiceTopic(any());
    }

    @Test
    void duplicateRejectionDoesNotNotifyCardServiceTwice() {
        order(CardReceivingMethod.DELIVERY_COURIER);

        processed.processDelivery(result(false));
        processed.processDelivery(result(false));

        verify(cards, times(1)).sendWithWait(eq("cards"), any());
        verifyNoInteractions(invoices);
    }

    @Test
    void earlyInvoiceCannotActivateCardWithoutDeliveryResult() {
        var order = order(CardReceivingMethod.DELIVERY_COURIER);
        assertThatThrownBy(() -> invoiceResponses.processingResponseInService(invoice()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        verifyNoInteractions(cards);
    }

    @Test
    void wrongTraceIsRejected() {
        var order = order(CardReceivingMethod.OFFICE);
        var result = result(true);
        result.setTraceId("wrong-trace");
        assertThatThrownBy(() -> processed.processDelivery(result)).isInstanceOf(IllegalArgumentException.class);
        assertThat(order.getOrderDelivery().getResultStatus()).isNull();
        verifyNoInteractions(invoices, cards);
    }

    @Test
    void pendingResultIsRejectedBeforeDatabaseAccess() {
        var message = result(true);
        message.setStatus(OrderStatus.PENDING);

        assertThatThrownBy(() -> processed.processDelivery(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid delivery result status");

        verifyNoInteractions(orders, invoices, cards);
    }

    @Test
    void successfulResultWithoutDeliveryIdIsRejectedBeforeDatabaseAccess() {
        var message = result(true);
        message.setProductId(null);

        assertThatThrownBy(() -> processed.processDelivery(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Delivery ID must be set for successful result");

        verifyNoInteractions(orders, invoices, cards);
    }

    @Test
    void rejectedResultWithoutReasonIsRejectedBeforeDatabaseAccess() {
        var message = result(false);
        message.setMessage(" ");

        assertThatThrownBy(() -> processed.processDelivery(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Rejection reason must be set");

        verifyNoInteractions(orders, invoices, cards);
    }
}
