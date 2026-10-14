package com.github.seecret1.order_service.service;

import com.github.seecret1.order_service.dto.card.OrderUpdateCardDto;
import com.github.seecret1.order_service.dto.invoice.OrderInvoiceDto;
import com.github.seecret1.order_service.kafka.CardActionMessaging;
import com.github.seecret1.order_service.service.impl.OrderUpdateCardServiceImpl;
import com.github.seecret1.order_service.service.processed.impl.OrderUpdateCardProcessingImpl;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderUpdateCardProcessingTest {
    private final OrderUpdateCardServiceImpl service = mock(OrderUpdateCardServiceImpl.class);
    private final CardActionMessaging messaging = mock(CardActionMessaging.class);
    private final OrderUpdateCardProcessingImpl processing = new OrderUpdateCardProcessingImpl(service, messaging);
    private final OrderUpdateCardDto request = mock(OrderUpdateCardDto.class);
    private final OrderInvoiceDto action = mock(OrderInvoiceDto.class);

    @Test void sendsOnlyAfterSavingAction() {
        when(request.getTraceId()).thenReturn("operation");
        when(service.saveOrder(request)).thenReturn(action);
        processing.processOrder(request);
        var ordered = inOrder(service, messaging);
        ordered.verify(service).saveOrder(request);
        ordered.verify(messaging).sendInitial(action);
    }

    @Test void sendFailureRecordsErrorAndRethrowsOriginalException() {
        when(request.getTraceId()).thenReturn("operation");
        var failure = new IllegalStateException("Kafka unavailable");
        when(service.saveOrder(request)).thenReturn(action);
        doThrow(failure).when(messaging).sendInitial(action);
        assertThatThrownBy(() -> processing.processOrder(request)).isSameAs(failure);
        verify(service).processingError(request, failure);
    }

    @Test void saveFailureRecordsErrorAndDoesNotSend() {
        var failure = new IllegalStateException("Database unavailable");
        when(service.saveOrder(request)).thenThrow(failure);
        assertThatThrownBy(() -> processing.processOrder(request)).isSameAs(failure);
        verify(service).processingError(request, failure);
        verifyNoInteractions(messaging);
    }

    @Test void errorRecordingFailureDoesNotHideOriginalException() {
        var failure = new IllegalStateException("Original failure");
        var updateFailure = new IllegalStateException("Cannot record error");
        when(service.saveOrder(request)).thenThrow(failure);
        doThrow(updateFailure).when(service).processingError(request, failure);
        assertThatThrownBy(() -> processing.processOrder(request)).isSameAs(failure);
        assertThat(failure.getSuppressed()).containsExactly(updateFailure);
    }
}
