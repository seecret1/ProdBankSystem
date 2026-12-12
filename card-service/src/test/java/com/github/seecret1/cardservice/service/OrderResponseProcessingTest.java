package com.github.seecret1.cardservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.dto.order.OrderStatus;
import com.github.seecret1.cardservice.dto.order.message.BaseMessage;
import com.github.seecret1.cardservice.service.processing.OrderProcessingServiceImpl;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderResponseProcessingTest {
    private final CardService cards = mock(CardService.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final OrderProcessingServiceImpl service =
            new OrderProcessingServiceImpl(notifications, cards, new ObjectMapper());

    private BaseMessage message(OrderStatus status, Object data) {
        var message = new BaseMessage();
        message.setStatus(status);
        message.setProductId("card");
        message.setData(data);
        return message;
    }

    @Test
    void activatesCardWithInvoiceFromSuccessfulOrder() {
        service.orderProcessing(message(OrderStatus.SUCCESS, Map.of("invoiceId", "invoice")));
        verify(cards).activateCard("card", "invoice");
    }

    @Test
    void successfulOrderWithoutInvoiceCannotActivateCard() {
        assertThatThrownBy(() -> service.orderProcessing(message(OrderStatus.SUCCESS, Map.of())))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(cards);
    }

    @Test
    void rejectionWithInvoiceListDoesNotTryToParseItAsCreatedInvoice() {
        service.orderProcessing(message(OrderStatus.REJECTED, List.of(Map.of("id", "old-invoice"))));
        verify(cards).rejectCard("card");
        verifyNoMoreInteractions(cards);
    }

    @Test
    void noCourierRejectionRejectsCard() {
        service.orderProcessing(message(OrderStatus.REJECTED, Map.of("status", "NOT_COURIER")));
        verify(cards).rejectCard("card");
        verifyNoMoreInteractions(cards);
    }
}
